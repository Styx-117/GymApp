package com.smartfit.gymApp.service;

import com.smartfit.gymApp.repository.AsistenciaDAO;
import com.smartfit.gymApp.repository.PageResult;
import com.smartfit.gymApp.validation.GestionValidator;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class AsistenciaService {
    private final AsistenciaDAO dao;
    public AsistenciaService(){this(new AsistenciaDAO());}
    public AsistenciaService(AsistenciaDAO dao){this.dao=Objects.requireNonNull(dao);}
    public PageResult<AsistenciaDAO.Fila> buscarPagina(String texto,int pagina,int tamanio){
        LocalDate hoy=LocalDate.now(java.time.ZoneId.of("America/Lima"));
        return dao.buscarPagina(texto,hoy.minusDays(90),hoy,pagina,tamanio);
    }
    public java.util.List<String[]> sociosConMembresiaVigente(){return dao.sociosConMembresiaVigente();}
    public boolean registrarEntrada(String codigo){
        GestionValidator.codigoSocio(codigo);
        return dao.registrarEntrada(codigo.trim().toUpperCase(java.util.Locale.ROOT),AuditoriaService.getInstance().getUsuarioActual());
    }
    /** RF14: historial navegable del socio, cargado en una lista doblemente enlazada. */
    public HistorialAsistencia historial(String codigo){
        GestionValidator.codigoSocio(codigo);
        String normal=codigo.trim().toUpperCase(java.util.Locale.ROOT);
        return new HistorialAsistencia(normal,dao.historial(normal));
    }
    public boolean registrarSalida(int id){GestionValidator.id(id,"una asistencia");return dao.registrarSalida(id,AuditoriaService.getInstance().getUsuarioActual());}
}
