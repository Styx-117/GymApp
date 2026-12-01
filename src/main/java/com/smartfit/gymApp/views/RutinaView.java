package com.smartfit.gymApp.views;

import com.smartfit.gymApp.model.Ejercicio;
import com.smartfit.gymApp.repository.PageResult;
import com.smartfit.gymApp.repository.RutinaDAO;
import com.smartfit.gymApp.service.RutinaService;
import com.smartfit.gymApp.service.SecuenciaRutina;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import javax.swing.*;

public class RutinaView extends DirectoryTableView {
    private final RutinaService servicio=new RutinaService();
    private final JTextField codigo=field(),nombre=field(),fecha=field();
    private final JComboBox<RutinaDAO.EntrenadorInfo> entrenadores=new JComboBox<>();
    private final JComboBox<RutinaDAO.EjercicioInfo> catalogo=new JComboBox<>();
    private final SecuenciaRutina secuencia=new SecuenciaRutina();
    private final DefaultListModel<String> secuenciaModelo=new DefaultListModel<>();
    private final JList<String> ejercicios=new JList<>(secuenciaModelo);
    private final JButton agregar=button("Agregar",false),subir=button("▲",false),bajar=button("▼",false),quitar=button("Quitar",false);
    private final JButton guardar=button("Guardar rutina",true),eliminar=button("Eliminar",false),nueva=button("Nueva",false),nuevoEjercicio=button("Añadir ejercicio",false),recargar=button("Actualizar catálogos",false);
    private Integer seleccion;
    private boolean catalogosCargados;

    public RutinaView(){
        super("Rutinas","Asigna ejercicios ordenados a cada socio y entrenador.",
                new String[]{"ID","Código socio","Socio","Rutina","Entrenador","Asignada","Ejercicios","Ejercicios seleccionados"},false);
        entrenadores.setBackground(INPUT);entrenadores.setForeground(java.awt.Color.WHITE);
        addField("Código socio *",codigo,160);addField("Nombre de rutina *",nombre,210);addField("Entrenador",entrenadores,220);addField("Fecha (AAAA-MM-DD)",fecha,170);
        catalogo.setBackground(INPUT);catalogo.setForeground(java.awt.Color.WHITE);
        ejercicios.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);ejercicios.setVisibleRowCount(4);ejercicios.setBackground(INPUT);ejercicios.setForeground(java.awt.Color.WHITE);
        JScrollPane selector=new JScrollPane(ejercicios);selector.setPreferredSize(new Dimension(320,110));selector.setBorder(BorderFactory.createLineBorder(new java.awt.Color(66,68,73)));
        JPanel alta=new JPanel(new BorderLayout(6,0));alta.setOpaque(false);alta.add(catalogo,BorderLayout.CENTER);alta.add(agregar,BorderLayout.EAST);
        JPanel orden=new JPanel(new java.awt.GridLayout(3,1,0,4));orden.setOpaque(false);orden.add(subir);orden.add(bajar);orden.add(quitar);
        JPanel selection=new JPanel(new BorderLayout(6,4));selection.setOpaque(false);
        selection.add(alta,BorderLayout.NORTH);selection.add(selector,BorderLayout.CENTER);selection.add(orden,BorderLayout.EAST);
        catalogo.addActionListener(e->actualizarAcciones());
        agregar.addActionListener(e->agregarEjercicio());subir.addActionListener(e->moverSeleccion(-1));
        bajar.addActionListener(e->moverSeleccion(1));quitar.addActionListener(e->quitarEjercicio());
        ejercicios.addListSelectionListener(e->{if(!e.getValueIsAdjusting())actualizarAcciones();});
        addField("Secuencia de ejercicios * (en orden)",selection,440,150);
        actions.add(guardar);actions.add(eliminar);actions.add(nueva);actions.add(nuevoEjercicio);actions.add(recargar);
        table.getColumnModel().removeColumn(table.getColumnModel().getColumn(7));
        guardar.addActionListener(e->guardar());eliminar.addActionListener(e->eliminar());nueva.addActionListener(e->{table.clearSelection();selectionChanged(null);});
        nuevoEjercicio.addActionListener(e->dialogoEjercicio());recargar.addActionListener(e->cargarCatalogos());
        fecha.setText(LocalDate.now(ZoneId.of("America/Lima")).toString());actualizarAcciones();
        addHierarchyListener(e->{if((e.getChangeFlags()&java.awt.event.HierarchyEvent.SHOWING_CHANGED)!=0&&isShowing()&&!catalogosCargados)cargarCatalogos();});
    }

    @Override protected PageResult<Object[]> fetchPage(String buscar,Boolean activo,int pagina,int tamanio){
        return servicio.buscarPagina(buscar,pagina,tamanio).map(r->{
            String lista=r.ejercicios().stream().map(Ejercicio::getNombre).reduce((a,b)->a+", "+b).orElse("");
            return new Object[]{r.id(),r.codigoSocio(),r.socio(),r.nombre(),r.entrenador(),r.fecha(),lista,r.ejercicios()};
        });
    }
    @Override protected void selectionChanged(Object[] fila){
        seleccion=fila==null?null:(Integer)fila[0];
        codigo.setText(fila==null?"":text(fila[1]));nombre.setText(fila==null?"":text(fila[3]));
        fecha.setText(fila==null?LocalDate.now(ZoneId.of("America/Lima")).toString():text(fila[5]));
        secuencia.vaciar();
        if(fila==null){entrenadores.setSelectedIndex(-1);}
        else {
            String coach=text(fila[4]);for(int i=0;i<entrenadores.getItemCount();i++)if(entrenadores.getItemAt(i).toString().equals(coach)){entrenadores.setSelectedIndex(i);break;}
            @SuppressWarnings("unchecked") List<Ejercicio> ordenados=(List<Ejercicio>)fila[7];ordenados.forEach(secuencia::agregar);
        }
        pintarSecuencia(-1);
        actualizarAcciones();
    }
    @Override protected void updateActions(){actualizarAcciones();}
    private void actualizarAcciones(){
        boolean listo=!isBusy();guardar.setEnabled(listo&&catalogosCargados);eliminar.setEnabled(listo&&seleccion!=null);
        nueva.setEnabled(listo);nuevoEjercicio.setEnabled(listo);recargar.setEnabled(listo);
        codigo.setEnabled(listo&&seleccion==null);nombre.setEnabled(listo);fecha.setEnabled(listo);
        entrenadores.setEnabled(listo&&catalogosCargados);ejercicios.setEnabled(listo&&catalogosCargados);
        int i=ejercicios.getSelectedIndex();boolean editable=listo&&catalogosCargados;
        catalogo.setEnabled(editable);agregar.setEnabled(editable&&catalogo.getSelectedItem()!=null);
        subir.setEnabled(editable&&i>0);bajar.setEnabled(editable&&i>=0&&i<secuencia.tamanio()-1);quitar.setEnabled(editable&&i>=0);
    }
    private void cargarCatalogos(){
        catalogosCargados=false;actualizarAcciones();
        new SwingWorker<Object[],Void>(){
            protected Object[] doInBackground(){return new Object[]{servicio.entrenadores(),servicio.catalogo()};}
            @SuppressWarnings("unchecked") protected void done(){try{
                List<RutinaDAO.EntrenadorInfo> trainers=(List<RutinaDAO.EntrenadorInfo>)get()[0];
                List<RutinaDAO.EjercicioInfo> catalog=(List<RutinaDAO.EjercicioInfo>)get()[1];
                entrenadores.removeAllItems();entrenadores.addItem(new RutinaDAO.EntrenadorInfo(0,"Sin asignar"));trainers.forEach(entrenadores::addItem);
                catalogo.removeAllItems();catalog.forEach(catalogo::addItem);catalogosCargados=true;selectionChanged(selectedRow());actualizarAcciones();
            }catch(Exception ex){catalogosCargados=false;warn("No se pudieron cargar entrenadores y ejercicios. Inténtalo de nuevo.");}}
        }.execute();
    }
    private void guardar(){
        try{
            LocalDate dia=LocalDate.parse(fecha.getText().trim());RutinaDAO.EntrenadorInfo coach=(RutinaDAO.EntrenadorInfo)entrenadores.getSelectedItem();
            List<Integer> ids=secuencia.ids();
            int id=seleccion==null?0:seleccion;String socio=codigo.getText().trim(),titulo=nombre.getText().trim();int idCoach=coach==null?0:coach.id();
            write("Rutina guardada",()->servicio.guardar(id,socio,titulo,idCoach,dia,ids));
        }catch(java.time.format.DateTimeParseException ex){warn("Escribe la fecha como AAAA-MM-DD.");}
    }
    private void eliminar(){
        if(seleccion==null)return;int id=seleccion;
        if(confirm("¿Eliminar la rutina seleccionada? Se conservarán el socio y el historial general."))
            write("Rutina eliminada",()->servicio.eliminar(id));
    }
    private void dialogoEjercicio(){
        JTextField n=field(),series=field(),reps=field(),descanso=field(),grupo=field();
        JPanel panel=new JPanel(new java.awt.GridLayout(0,2,8,6));
        panel.add(label("Nombre"));panel.add(n);panel.add(label("Series"));panel.add(series);panel.add(label("Repeticiones"));panel.add(reps);
        panel.add(label("Descanso (segundos)"));panel.add(descanso);panel.add(label("Grupo muscular"));panel.add(grupo);
        if(JOptionPane.showConfirmDialog(this,panel,"Nuevo ejercicio",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        try{
            int s=Integer.parseInt(series.getText().trim()),r=Integer.parseInt(reps.getText().trim()),d=Integer.parseInt(descanso.getText().trim());
            servicio.crearEjercicio(n.getText(),s,r,d,grupo.getText());cargarCatalogos();
        }catch(NumberFormatException ex){warn("Series, repeticiones y descanso deben ser números enteros.");}
        catch(IllegalArgumentException ex){warn(ex.getMessage());}
    }

    private void agregarEjercicio(){
        RutinaDAO.EjercicioInfo info=(RutinaDAO.EjercicioInfo)catalogo.getSelectedItem();if(info==null)return;
        try{secuencia.agregar(info.ejercicio());pintarSecuencia(secuencia.tamanio()-1);}
        catch(IllegalArgumentException ex){warn(ex.getMessage());}
    }
    private void moverSeleccion(int paso){
        int i=ejercicios.getSelectedIndex();if(i<0)return;
        pintarSecuencia(paso<0?secuencia.subir(i):secuencia.bajar(i));
    }
    private void quitarEjercicio(){
        int i=ejercicios.getSelectedIndex();if(i<0)return;
        secuencia.quitar(i);pintarSecuencia(Math.min(i,secuencia.tamanio()-1));
    }
    /** Vuelve a dibujar la lista desde la estructura enlazada, que es la fuente del orden. */
    private void pintarSecuencia(int seleccionar){
        secuenciaModelo.clear();
        List<Ejercicio> lista=secuencia.ejercicios();
        for(int i=0;i<lista.size();i++){Ejercicio e=lista.get(i);
            secuenciaModelo.addElement((i+1)+". "+e.getNombre()+" · "+e.getSeries()+"x"+e.getRepeticiones());}
        if(seleccionar>=0&&seleccionar<secuenciaModelo.size())ejercicios.setSelectedIndex(seleccionar);
        actualizarAcciones();
    }
}
