package com.smartfit.gymApp.views;

import com.smartfit.gymApp.repository.AsistenciaDAO;
import com.smartfit.gymApp.repository.PageResult;
import com.smartfit.gymApp.service.AsistenciaService;
import java.util.List;
import javax.swing.*;

public class AsistenciaView extends DirectoryTableView {
    private final AsistenciaService servicio=new AsistenciaService();
    private final JComboBox<SocioOption> socio=new JComboBox<>();
    private final JButton entrada=button("Registrar entrada",true),salida=button("Registrar salida",false),recargar=button("Actualizar socios",false);
    private Integer seleccion;
    private boolean sociosCargados;
    private record SocioOption(String codigo,String nombre){@Override public String toString(){return codigo+" · "+nombre;}}

    public AsistenciaView(){
        super("Asistencia","Registra entradas y salidas; el historial muestra los últimos 90 días.",
                new String[]{"ID","Código socio","Socio","Fecha","Entrada","Salida"},false);
        socio.setBackground(INPUT);socio.setForeground(java.awt.Color.WHITE);
        addField("Socio con membresía vigente",socio,300);actions.add(entrada);actions.add(salida);actions.add(recargar);
        entrada.addActionListener(e->registrarEntrada());salida.addActionListener(e->registrarSalida());recargar.addActionListener(e->cargarSocios());
        socio.setEnabled(false);actualizarAcciones();
        addHierarchyListener(e->{if((e.getChangeFlags()&java.awt.event.HierarchyEvent.SHOWING_CHANGED)!=0&&isShowing()&&!sociosCargados)cargarSocios();});
    }
    @Override protected PageResult<Object[]> fetchPage(String buscar,Boolean activo,int pagina,int tamanio){
        return servicio.buscarPagina(buscar,pagina,tamanio).map(a->new Object[]{a.id(),a.codigoSocio(),a.socio(),a.fecha(),
                a.entrada()==null?"—":a.entrada().withNano(0),a.salida()==null?"En sala":a.salida().withNano(0)});
    }
    @Override protected void selectionChanged(Object[] fila){seleccion=fila==null?null:(Integer)fila[0];actualizarAcciones();}
    @Override protected void updateActions(){actualizarAcciones();}
    private void actualizarAcciones(){
        boolean listo=!isBusy();entrada.setEnabled(listo&&socio.getSelectedItem()!=null);
        int fila=seleccion==null?-1:rowFor(seleccion);
        salida.setEnabled(listo&&fila>=0&&"En sala".equals(text(model.getValueAt(fila,5))));
        recargar.setEnabled(listo);socio.setEnabled(listo&&sociosCargados);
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
}
