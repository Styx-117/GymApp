package com.smartfit.gymApp.views;

import com.smartfit.gymApp.model.Ejercicio;
import com.smartfit.gymApp.repository.PageResult;
import com.smartfit.gymApp.repository.RutinaDAO;
import com.smartfit.gymApp.service.RutinaService;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class RutinaView extends DirectoryTableView {
    private final RutinaService servicio=new RutinaService();
    private final JTextField codigo=field(),nombre=field(),fecha=field();
    private final JComboBox<RutinaDAO.EntrenadorInfo> entrenadores=new JComboBox<>();
    private final DefaultListModel<RutinaDAO.EjercicioInfo> ejerciciosModelo=new DefaultListModel<>();
    private final JList<RutinaDAO.EjercicioInfo> ejercicios=new JList<>(ejerciciosModelo);
    private final JButton guardar=button("Guardar rutina",true),eliminar=button("Eliminar",false),nueva=button("Nueva",false),nuevoEjercicio=button("Añadir ejercicio",false),recargar=button("Actualizar catálogos",false);
    private Integer seleccion;
    private boolean catalogosCargados;

    public RutinaView(){
        super("Rutinas","Asigna ejercicios ordenados a cada socio y entrenador.",
                new String[]{"ID","Código socio","Socio","Rutina","Entrenador","Asignada","Ejercicios","Ejercicios seleccionados"},false);
        entrenadores.setBackground(INPUT);entrenadores.setForeground(java.awt.Color.WHITE);
        addField("Código socio *",codigo,160);addField("Nombre de rutina *",nombre,210);addField("Entrenador",entrenadores,220);addField("Fecha (AAAA-MM-DD)",fecha,170);
        ejercicios.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);ejercicios.setVisibleRowCount(4);ejercicios.setBackground(INPUT);ejercicios.setForeground(java.awt.Color.WHITE);
        JScrollPane selector=new JScrollPane(ejercicios);selector.setPreferredSize(new Dimension(280,95));selector.setBorder(BorderFactory.createLineBorder(new java.awt.Color(66,68,73)));
        JPanel selection=new JPanel(new BorderLayout(0,4));selection.setOpaque(false);selection.add(label("Ejercicios * · selección múltiple"),BorderLayout.NORTH);selection.add(selector,BorderLayout.CENTER);
        addField("Ejercicios",selection,300);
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
            List<Integer> ids=r.ejercicios().stream().map(Ejercicio::getIdEjercicio).toList();
            return new Object[]{r.id(),r.codigoSocio(),r.socio(),r.nombre(),r.entrenador(),r.fecha(),lista,ids};
        });
    }
    @Override protected void selectionChanged(Object[] fila){
        seleccion=fila==null?null:(Integer)fila[0];
        codigo.setText(fila==null?"":text(fila[1]));nombre.setText(fila==null?"":text(fila[3]));
        fecha.setText(fila==null?LocalDate.now(ZoneId.of("America/Lima")).toString():text(fila[5]));
        if(fila==null){entrenadores.setSelectedIndex(-1);ejercicios.clearSelection();}
        else {
            String coach=text(fila[4]);for(int i=0;i<entrenadores.getItemCount();i++)if(entrenadores.getItemAt(i).toString().equals(coach)){entrenadores.setSelectedIndex(i);break;}
            @SuppressWarnings("unchecked") List<Integer> ids=(List<Integer>)fila[7];List<Integer> indices=new ArrayList<>();
            for(int i=0;i<ejerciciosModelo.size();i++)if(ids.contains(ejerciciosModelo.get(i).ejercicio().getIdEjercicio()))indices.add(i);
            ejercicios.setSelectedIndices(indices.stream().mapToInt(Integer::intValue).toArray());
        }
        actualizarAcciones();
    }
    @Override protected void updateActions(){actualizarAcciones();}
    private void actualizarAcciones(){
        boolean listo=!isBusy();guardar.setEnabled(listo&&catalogosCargados);eliminar.setEnabled(listo&&seleccion!=null);
        nueva.setEnabled(listo);nuevoEjercicio.setEnabled(listo);recargar.setEnabled(listo);
        codigo.setEnabled(listo&&seleccion==null);nombre.setEnabled(listo);fecha.setEnabled(listo);
        entrenadores.setEnabled(listo&&catalogosCargados);ejercicios.setEnabled(listo&&catalogosCargados);
    }
    private void cargarCatalogos(){
        catalogosCargados=false;actualizarAcciones();
        new SwingWorker<Object[],Void>(){
            protected Object[] doInBackground(){return new Object[]{servicio.entrenadores(),servicio.catalogo()};}
            @SuppressWarnings("unchecked") protected void done(){try{
                List<RutinaDAO.EntrenadorInfo> trainers=(List<RutinaDAO.EntrenadorInfo>)get()[0];
                List<RutinaDAO.EjercicioInfo> catalog=(List<RutinaDAO.EjercicioInfo>)get()[1];
                entrenadores.removeAllItems();entrenadores.addItem(new RutinaDAO.EntrenadorInfo(0,"Sin asignar"));trainers.forEach(entrenadores::addItem);
                ejerciciosModelo.clear();catalog.forEach(ejerciciosModelo::addElement);catalogosCargados=true;selectionChanged(selectedRow());actualizarAcciones();
            }catch(Exception ex){catalogosCargados=false;warn("No se pudieron cargar entrenadores y ejercicios. Inténtalo de nuevo.");}}
        }.execute();
    }
    private void guardar(){
        try{
            LocalDate dia=LocalDate.parse(fecha.getText().trim());RutinaDAO.EntrenadorInfo coach=(RutinaDAO.EntrenadorInfo)entrenadores.getSelectedItem();
            List<Integer> ids=ejercicios.getSelectedValuesList().stream().map(e->e.ejercicio().getIdEjercicio()).toList();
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
}
