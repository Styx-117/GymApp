package com.smartfit.gymApp.views;

import com.smartfit.gymApp.repository.AsistenciaDAO;
import com.smartfit.gymApp.repository.PageResult;
import com.smartfit.gymApp.model.Asistencia;
import com.smartfit.gymApp.service.AsistenciaService;
import com.smartfit.gymApp.service.HistorialAsistencia;
import com.smartfit.gymApp.structures.listas.ListaDoblementeEnlazada;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.*;

public class AsistenciaView extends DirectoryTableView {
    private final AsistenciaService servicio=new AsistenciaService();
    private final JComboBox<SocioOption> socio=new JComboBox<>();
    private final JButton entrada=button("Registrar entrada",true),salida=button("Registrar salida",false),recargar=button("Actualizar socios",false),historial=button("Ver historial",false);
    private Integer seleccion;
    private String codigoSeleccion;
    private boolean sociosCargados;
    private record SocioOption(String codigo,String nombre){@Override public String toString(){return codigo+" · "+nombre;}}

    public AsistenciaView(){
        super("Asistencia","Registra entradas y salidas; el historial muestra los últimos 90 días.",
                new String[]{"ID","Código socio","Socio","Fecha","Entrada","Salida"},false);
        socio.setBackground(INPUT);socio.setForeground(java.awt.Color.WHITE);
        addField("Socio con membresía vigente",socio,300);actions.add(entrada);actions.add(salida);actions.add(historial);actions.add(recargar);
        historial.addActionListener(e->verHistorial());
        socio.addActionListener(e->actualizarAcciones());
        entrada.addActionListener(e->registrarEntrada());salida.addActionListener(e->registrarSalida());recargar.addActionListener(e->cargarSocios());
        socio.setEnabled(false);actualizarAcciones();
        addHierarchyListener(e->{if((e.getChangeFlags()&java.awt.event.HierarchyEvent.SHOWING_CHANGED)!=0&&isShowing()&&!sociosCargados)cargarSocios();});
    }
    @Override protected PageResult<Object[]> fetchPage(String buscar,Boolean activo,int pagina,int tamanio){
        return servicio.buscarPagina(buscar,pagina,tamanio).map(a->new Object[]{a.id(),a.codigoSocio(),a.socio(),a.fecha(),
                a.entrada()==null?"—":a.entrada().withNano(0),a.salida()==null?"En sala":a.salida().withNano(0)});
    }
    @Override protected void selectionChanged(Object[] fila){seleccion=fila==null?null:(Integer)fila[0];codigoSeleccion=fila==null?null:text(fila[1]);actualizarAcciones();}
    @Override protected void updateActions(){actualizarAcciones();}
    private void actualizarAcciones(){
        boolean listo=!isBusy();entrada.setEnabled(listo&&socio.getSelectedItem()!=null);
        int fila=seleccion==null?-1:rowFor(seleccion);
        salida.setEnabled(listo&&fila>=0&&"En sala".equals(text(model.getValueAt(fila,5))));
        recargar.setEnabled(listo);socio.setEnabled(listo&&sociosCargados);
        historial.setEnabled(listo&&codigoHistorial()!=null);
    }
    private int rowFor(int id){for(int i=0;i<model.getRowCount();i++)if(Integer.valueOf(id).equals(model.getValueAt(i,0)))return i;return -1;}
    private void cargarSocios(){
        sociosCargados=false;socio.removeAllItems();socio.setEnabled(false);
        new SwingWorker<List<String[]>,Void>(){
            protected List<String[]> doInBackground(){return servicio.sociosConMembresiaVigente();}
            protected void done(){try{for(String[] s:get())socio.addItem(new SocioOption(s[0],s[1]));sociosCargados=true;actualizarAcciones();
                if(socio.getItemCount()==0)warn("No hay socios activos con una membresía vigente.");
            }catch(Exception ex){sociosCargados=false;warn("No se pudo cargar la lista de socios. Inténtalo de nuevo.");}}
        }.execute();
    }
    private void registrarEntrada(){
        SocioOption option=(SocioOption)socio.getSelectedItem();if(option==null)return;
        write("Entrada registrada",()->servicio.registrarEntrada(option.codigo()));
    }
    private void registrarSalida(){if(seleccion!=null){int id=seleccion;write("Salida registrada",()->servicio.registrarSalida(id));}}

    /** Socio de la fila seleccionada; si no hay fila, el del selector. */
    private String codigoHistorial(){
        if(codigoSeleccion!=null&&!codigoSeleccion.isBlank())return codigoSeleccion;
        SocioOption option=(SocioOption)socio.getSelectedItem();return option==null?null:option.codigo();
    }
    private void verHistorial(){
        String codigo=codigoHistorial();if(codigo==null)return;
        historial.setEnabled(false);
        new SwingWorker<HistorialAsistencia,Void>(){
            protected HistorialAsistencia doInBackground(){return servicio.historial(codigo);}
            protected void done(){
                actualizarAcciones();
                try{mostrarHistorial(get());}
                catch(Exception ex){warn("No se pudo cargar el historial del socio. Inténtalo de nuevo.");}
            }
        }.execute();
    }
    private void mostrarHistorial(HistorialAsistencia h){
        if(h.estaVacio()){warn("El socio "+h.getCodigoSocio()+" todavía no registra asistencias.");return;}
        HistorialAsistencia.Resumen r=h.resumen();
        AtomicReference<ListaDoblementeEnlazada<Asistencia>.Cursor> cursor=new AtomicReference<>(h.desdeMasReciente());
        JLabel detalle=new JLabel();detalle.setForeground(java.awt.Color.WHITE);detalle.setFont(detalle.getFont().deriveFont(15f));
        JLabel posicion=new JLabel();posicion.setForeground(java.awt.Color.LIGHT_GRAY);
        JButton anterior=button("◀ Más antigua",false),siguiente=button("Más reciente ▶",false),primera=button("Primera visita",false),ultima=button("Última visita",false);
        Runnable pintar=()->{
            var c=cursor.get();Asistencia a=c.actual();
            detalle.setText("<html><b>"+a.getFecha()+"</b> &nbsp; Entrada: "+hora(a.getHoraEntrada())+" &nbsp; Salida: "
                    +(a.getHoraSalida()==null?"En sala":hora(a.getHoraSalida()))+"</html>");
            posicion.setText("Visita "+c.posicion()+" de "+h.tamanio());
            anterior.setEnabled(c.tieneAnterior());siguiente.setEnabled(c.tieneSiguiente());
        };
        anterior.addActionListener(e->{cursor.get().anterior();pintar.run();});
        siguiente.addActionListener(e->{cursor.get().siguiente();pintar.run();});
        primera.addActionListener(e->{cursor.set(h.desdePrimera());pintar.run();});
        ultima.addActionListener(e->{cursor.set(h.desdeMasReciente());pintar.run();});
        JLabel resumen=new JLabel("<html>Visitas: <b>"+r.visitas()+"</b> &nbsp;·&nbsp; Desde: <b>"+r.primera()+"</b> &nbsp;·&nbsp; Última: <b>"+r.ultima()
                +"</b><br>Permanencia promedio: <b>"+r.minutosPromedio()+" min</b>"+(r.enSala()>0?" &nbsp;·&nbsp; Ahora en sala":"")+"</html>");
        resumen.setForeground(java.awt.Color.LIGHT_GRAY);
        JPanel nav=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT,6,0));nav.setOpaque(false);
        nav.add(primera);nav.add(anterior);nav.add(siguiente);nav.add(ultima);
        JPanel panel=new JPanel(new java.awt.GridLayout(0,1,0,10));panel.setBackground(BACKGROUND);panel.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        panel.add(resumen);panel.add(detalle);panel.add(posicion);panel.add(nav);
        pintar.run();
        JOptionPane.showMessageDialog(this,panel,"Historial de asistencia · "+h.getCodigoSocio(),JOptionPane.PLAIN_MESSAGE);
    }
    private static String hora(java.time.LocalTime t){return t==null?"—":t.withNano(0).withSecond(0).toString();}
}
