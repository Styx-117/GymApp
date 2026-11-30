package com.smartfit.gymApp.service;

import com.smartfit.gymApp.model.Ejercicio;
import com.smartfit.gymApp.repository.PageResult;
import com.smartfit.gymApp.repository.RutinaDAO;
import com.smartfit.gymApp.validation.GestionValidator;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class RutinaService {
    private final RutinaDAO dao;
    public RutinaService(){this(new RutinaDAO());}
    public RutinaService(RutinaDAO dao){this.dao=Objects.requireNonNull(dao);}
    public PageResult<RutinaDAO.Fila> buscarPagina(String buscar,int pagina,int tamanio){return dao.buscarPagina(buscar,pagina,tamanio);}
    public List<RutinaDAO.EntrenadorInfo> entrenadores(){return dao.entrenadores();}
    public List<RutinaDAO.EjercicioInfo> catalogo(){return dao.catalogo();}
    public boolean guardar(int id,String codigo,String nombre,int entrenador,LocalDate fecha,List<Integer> ejercicios){
        GestionValidator.codigoSocio(codigo);GestionValidator.requerido(nombre,100,"El nombre de la rutina");
        if(fecha==null)throw new IllegalArgumentException("La fecha de asignación es obligatoria.");
        if(entrenador<0)throw new IllegalArgumentException("Selecciona un entrenador válido.");
        if(ejercicios==null||ejercicios.isEmpty())throw new IllegalArgumentException("Selecciona al menos un ejercicio.");
        if(new HashSet<>(ejercicios).size()!=ejercicios.size()||ejercicios.stream().anyMatch(n->n==null||n<=0))
            throw new IllegalArgumentException("La selección de ejercicios no es válida.");
        return dao.guardar(id,codigo.trim().toUpperCase(java.util.Locale.ROOT),nombre.trim(),entrenador,fecha,
                List.copyOf(ejercicios),AuditoriaService.getInstance().getUsuarioActual());
    }
    public boolean crearEjercicio(String nombre,int series,int repeticiones,int descanso,String grupo){
        GestionValidator.requerido(nombre,100,"El nombre del ejercicio");GestionValidator.requerido(grupo,50,"El grupo muscular");
        if(series<=0||repeticiones<=0||descanso<0)throw new IllegalArgumentException("Series y repeticiones deben ser positivas; el descanso no puede ser negativo.");
        return dao.crearEjercicio(new Ejercicio(0,nombre.trim(),series,repeticiones,descanso,grupo.trim()));
    }
    public boolean eliminar(int id){GestionValidator.id(id,"una rutina");return dao.eliminar(id,AuditoriaService.getInstance().getUsuarioActual());}
}
