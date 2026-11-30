package com.smartfit.gymApp.service;

import com.smartfit.gymApp.repository.AsistenciaDAO;
import com.smartfit.gymApp.repository.MembresiaDAO;
import com.smartfit.gymApp.repository.RutinaDAO;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ModulosPendientesServiceTest {
    @Test void membresiaValidaPlanFechasYMedioDePagoAntesDeGuardar(){
        MembresiaFake dao=new MembresiaFake();MembresiaService service=new MembresiaService(dao);
        assertThrows(IllegalArgumentException.class,()->service.crear("SM-1",0,LocalDate.now(),"TARJETA"));
        assertThrows(IllegalArgumentException.class,()->service.crear("SM-1",1,LocalDate.now(),"PENDIENTE"));
        assertThrows(IllegalArgumentException.class,()->service.crear("SM-1",1,LocalDate.now(),null));
        assertEquals(0,dao.llamadas);
        assertTrue(service.crear(" sm-1 ",1,LocalDate.of(2026,1,1),"EFECTIVO"));
        assertEquals("SM-1",dao.codigo);
    }

    @Test void planesRechazanDuracionOPrecioInvalidos(){
        MembresiaFake dao=new MembresiaFake();MembresiaService service=new MembresiaService(dao);
        assertThrows(IllegalArgumentException.class,()->service.crearPlan("Mensual","",0,BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class,()->service.crearPlan("Mensual","",1,new BigDecimal("-0.01")));
        assertEquals(0,dao.llamadas);
        assertTrue(service.crearPlan(" Mensual "," ",1,new BigDecimal("49.90")));
        assertEquals("Mensual",dao.plan);
    }

    @Test void asistenciaRechazaSocioVacioAntesDeIntentarRegistrar(){
        AsistenciaFake dao=new AsistenciaFake();AsistenciaService service=new AsistenciaService(dao);
        assertThrows(IllegalArgumentException.class,()->service.registrarEntrada(" "));
        assertEquals(0,dao.llamadas);
        assertTrue(service.registrarEntrada(" sm-25 "));
        assertEquals("SM-25",dao.codigo);
    }

    @Test void rutinaRequiereEjerciciosUnicosYConservaSuOrden(){
        RutinaFake dao=new RutinaFake();RutinaService service=new RutinaService(dao);
        assertThrows(IllegalArgumentException.class,()->service.guardar(0,"SM-1","Fuerza",0,LocalDate.now(),List.of()));
        assertThrows(IllegalArgumentException.class,()->service.guardar(0,"SM-1","Fuerza",0,LocalDate.now(),List.of(2,2)));
        assertEquals(0,dao.llamadas);
        assertTrue(service.guardar(0," sm-1 "," Fuerza ",0,LocalDate.now(),List.of(3,1)));
        assertEquals("SM-1",dao.codigo);assertEquals(List.of(3,1),dao.ejercicios);
    }

    private static class MembresiaFake extends MembresiaDAO {
        int llamadas;String codigo,plan;
        @Override public boolean crearPlan(String n,String d,int meses,BigDecimal precio,int usuario){plan=n;return true;}
        @Override public boolean crear(String c,int p,LocalDate f,String metodo,int usuario){llamadas++;codigo=c;return true;}
    }
    private static class AsistenciaFake extends AsistenciaDAO {
        int llamadas;String codigo;
        @Override public boolean registrarEntrada(String c,int usuario){llamadas++;codigo=c;return true;}
    }
    private static class RutinaFake extends RutinaDAO {
        int llamadas;String codigo;List<Integer> ejercicios;
        @Override public boolean guardar(int id,String c,String n,int e,LocalDate f,List<Integer> xs,int usuario){llamadas++;codigo=c;ejercicios=xs;return true;}
    }
}
