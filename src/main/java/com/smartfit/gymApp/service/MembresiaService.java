package com.smartfit.gymApp.service;

import com.smartfit.gymApp.repository.MembresiaDAO;
import com.smartfit.gymApp.repository.PageResult;
import com.smartfit.gymApp.validation.GestionValidator;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class MembresiaService {
    private final MembresiaDAO dao;
    public MembresiaService(){this(new MembresiaDAO());}
    public MembresiaService(MembresiaDAO dao){this.dao=Objects.requireNonNull(dao);}
    public java.util.List<MembresiaDAO.PlanInfo> planes(){return dao.planes();}
    public PageResult<MembresiaDAO.Fila> buscarPagina(String buscar,int pagina,int tamanio){return dao.buscarPagina(buscar,pagina,tamanio);}
    public boolean crearPlan(String nombre,String descripcion,int meses,BigDecimal precio){
        GestionValidator.requerido(nombre,50,"El nombre del plan");GestionValidator.opcional(descripcion,200,"La descripción");
        if(meses<=0)throw new IllegalArgumentException("La duración del plan debe ser mayor que cero.");
        if(precio==null||precio.signum()<0)throw new IllegalArgumentException("El precio debe ser cero o mayor.");
        return dao.crearPlan(nombre.trim(),descripcion==null||descripcion.isBlank()?null:descripcion.trim(),meses,precio,
                AuditoriaService.getInstance().getUsuarioActual());
    }
    public boolean crear(String codigo,int idPlan,LocalDate inicio,String metodoPago){
        GestionValidator.codigoSocio(codigo);GestionValidator.id(idPlan,"un plan");
        if(inicio==null)throw new IllegalArgumentException("La fecha de inicio es obligatoria.");
        if(metodoPago==null||!java.util.Set.of("EFECTIVO","TARJETA","TRANSFERENCIA").contains(metodoPago))
            throw new IllegalArgumentException("Selecciona un método de pago válido.");
        return dao.crear(codigo.trim().toUpperCase(java.util.Locale.ROOT),idPlan,inicio,metodoPago,
                AuditoriaService.getInstance().getUsuarioActual());
    }
    public boolean cancelar(int id){
        GestionValidator.id(id,"una membresía");
        return dao.cancelar(id,AuditoriaService.getInstance().getUsuarioActual());
    }
}
