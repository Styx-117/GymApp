package com.smartfit.gymApp.views;

import com.smartfit.gymApp.repository.MembresiaDAO;
import com.smartfit.gymApp.repository.PageResult;
import com.smartfit.gymApp.service.MembresiaService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import javax.swing.*;

public class MembresiaView extends DirectoryTableView {
    private final MembresiaService servicio=new MembresiaService();
    private final JTextField codigo=field(),inicio=field();
    private final JComboBox<MembresiaDAO.PlanInfo> planes=new JComboBox<>();
    private final JComboBox<String> metodoPago=new JComboBox<>(new String[]{"EFECTIVO","TARJETA","TRANSFERENCIA"});
    private final JButton crear=button("Crear y registrar pago",true),cancelar=button("Cancelar membresía",false),limpiar=button("Nueva",false),nuevoPlan=button("Crear plan",false);
    private Integer seleccion;
    private boolean planesCargados;

    public MembresiaView(){
        super("Membresías","Registra planes y pagos. Busca «vencida» o «por_vencer» para ver vencimientos (RF08).",
                new String[]{"ID","Código socio","Socio","Plan","Inicio","Fin","Estado","Precio"},false);
        planes.setBackground(INPUT);planes.setForeground(java.awt.Color.WHITE);
        metodoPago.setBackground(INPUT);metodoPago.setForeground(java.awt.Color.WHITE);
        addField("Código socio *",codigo,160);addField("Plan *",planes,270);addField("Inicio (AAAA-MM-DD)",inicio,180);addField("Método de pago",metodoPago,170);
        actions.add(crear);actions.add(cancelar);actions.add(limpiar);actions.add(nuevoPlan);
        crear.addActionListener(e->guardar());cancelar.addActionListener(e->cancelar());nuevoPlan.addActionListener(e->dialogoPlan());
        limpiar.addActionListener(e->{table.clearSelection();selectionChanged(null);});
        inicio.setText(LocalDate.now(ZoneId.of("America/Lima")).toString());planes.setEnabled(false);actualizarAcciones();
        addHierarchyListener(e->{if((e.getChangeFlags()&java.awt.event.HierarchyEvent.SHOWING_CHANGED)!=0&&isShowing()&&!planesCargados)cargarPlanes();});
    }

    private void cargarPlanes(){
        planesCargados=true;
        new SwingWorker<List<MembresiaDAO.PlanInfo>,Void>(){
            protected List<MembresiaDAO.PlanInfo> doInBackground(){return servicio.planes();}
            protected void done(){try{for(var p:get())planes.addItem(p);planes.setEnabled(planes.getItemCount()>0);
                actualizarAcciones();
                if(planes.getItemCount()==0)warn("No hay planes registrados. Registra un plan en la base de datos antes de crear membresías.");
            }catch(Exception ex){planesCargados=false;actualizarAcciones();warn("No se pudieron cargar los planes. Pulsa Actualizar y vuelve a entrar al módulo.");}}
        }.execute();
    }
    @Override protected PageResult<Object[]> fetchPage(String buscar,Boolean activo,int pagina,int tamanio){
        return servicio.buscarPagina(buscar,pagina,tamanio).map(m->new Object[]{m.id(),m.codigoSocio(),m.socio(),m.plan(),m.inicio(),m.fin(),m.estado(),"S/ "+m.precio()});
    }
    @Override protected void selectionChanged(Object[] fila){
        seleccion=fila==null?null:(Integer)fila[0];
        if(fila==null){codigo.setText("");inicio.setText(LocalDate.now(ZoneId.of("America/Lima")).toString());}
        else {codigo.setText(text(fila[1]));inicio.setText(text(fila[4]));}
        actualizarAcciones();
    }
    @Override protected void updateActions(){actualizarAcciones();}
    private void actualizarAcciones(){
        boolean listo=!isBusy();crear.setEnabled(listo&&seleccion==null&&planes.getItemCount()>0);cancelar.setEnabled(listo&&seleccion!=null);
        limpiar.setEnabled(listo);nuevoPlan.setEnabled(listo);codigo.setEnabled(listo&&seleccion==null);inicio.setEnabled(listo&&seleccion==null);
        planes.setEnabled(listo&&planesCargados&&seleccion==null);metodoPago.setEnabled(listo&&seleccion==null);
    }
    private void guardar(){
        try{
            LocalDate fecha=LocalDate.parse(inicio.getText().trim());
            MembresiaDAO.PlanInfo plan=(MembresiaDAO.PlanInfo)planes.getSelectedItem();
            if(plan==null){warn("Selecciona un plan.");return;}
            String socio=codigo.getText().trim();
            String forma=(String)metodoPago.getSelectedItem();
            write("Membresía creada y pago registrado",()->servicio.crear(socio,plan.id(),fecha,forma));
        }catch(java.time.format.DateTimeParseException ex){warn("Escribe la fecha como AAAA-MM-DD.");}
    }
    private void cancelar(){
        if(seleccion==null)return;int id=seleccion;
        if(confirm("¿Cancelar la membresía seleccionada? El historial de pagos se conservará."))
            write("Membresía cancelada",()->servicio.cancelar(id));
    }
    private void dialogoPlan(){
        JTextField nombre=field(),descripcion=field(),meses=field(),precio=field();
        JPanel panel=new JPanel(new java.awt.GridLayout(0,2,8,6));
        panel.add(label("Nombre"));panel.add(nombre);panel.add(label("Descripción"));panel.add(descripcion);
        panel.add(label("Duración (meses)"));panel.add(meses);panel.add(label("Precio (S/)"));panel.add(precio);
        if(JOptionPane.showConfirmDialog(this,panel,"Nuevo plan",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        try{
            int duracion=Integer.parseInt(meses.getText().trim());java.math.BigDecimal monto=new java.math.BigDecimal(precio.getText().trim());
            String titulo=nombre.getText(),detalle=descripcion.getText();nuevoPlan.setEnabled(false);
            new SwingWorker<List<MembresiaDAO.PlanInfo>,Void>(){
                protected List<MembresiaDAO.PlanInfo> doInBackground(){
                    if(!servicio.crearPlan(titulo,detalle,duracion,monto))throw new IllegalStateException("No se pudo crear el plan.");
                    return servicio.planes();
                }
                protected void done(){try{
                    planes.removeAllItems();for(var p:get())planes.addItem(p);
                    planesCargados=true;actualizarAcciones();refreshData();
                }catch(Exception ex){planesCargados=false;actualizarAcciones();warn(ex.getCause()==null?"No se pudo crear el plan.":ex.getCause().getMessage());}}
            }.execute();
        }catch(NumberFormatException ex){warn("La duración y el precio deben ser números válidos; usa punto para los decimales.");}
        catch(IllegalArgumentException ex){warn(ex.getMessage());}
    }
}
