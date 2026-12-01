package com.smartfit.gymApp.repository;

import com.smartfit.gymApp.config.ConexionBD;
import com.smartfit.gymApp.model.Ejercicio;
import com.smartfit.gymApp.service.AuditoriaService;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@org.springframework.stereotype.Repository
public class RutinaDAO {
    public record Fila(int id,String codigoSocio,String socio,String nombre,String entrenador,LocalDate fecha,List<Ejercicio> ejercicios) {
        public Fila { ejercicios=List.copyOf(ejercicios); }
    }
    public record EntrenadorInfo(int id,String nombre) { @Override public String toString(){return nombre;} }
    public record EjercicioInfo(Ejercicio ejercicio) { @Override public String toString(){return ejercicio.getNombre()+" · "+ejercicio.getGrupoMuscular();} }

    public PageResult<Fila> buscarPagina(String buscar,int pagina,int tamanio) {
        if(pagina<0||tamanio<1||tamanio>200)throw new IllegalArgumentException("Página o cantidad de registros no válida.");
        String filtro=buscar==null?"":buscar.trim().toLowerCase(Locale.ROOT);
        boolean texto=!filtro.isEmpty();
        // Igual que en membresías: sin texto se cuenta sobre rutina sola y los nombres se unen solo en la página.
        String sql="WITH filtrados AS NOT MATERIALIZED (SELECT r.id_rutina,r.codigo_socio,r.nombre,r.id_entrenador,r.fecha_asignacion FROM rutina r"
                +(texto?" JOIN socio s USING(codigo_socio) LEFT JOIN entrenador e USING(id_entrenador) "
                        +"WHERE POSITION(? IN LOWER(CONCAT_WS(' ',r.codigo_socio,s.nombre,s.apellido,r.nombre,e.nombre,e.apellido)))>0":"")
                +"), pagina AS (SELECT f.id_rutina,f.codigo_socio,s.nombre||' '||s.apellido socio,f.nombre,"
                +"COALESCE(e.nombre||' '||e.apellido,'Sin asignar') entrenador,f.fecha_asignacion "
                +"FROM (SELECT * FROM filtrados ORDER BY fecha_asignacion DESC,id_rutina DESC LIMIT ? OFFSET ?) f "
                +"JOIN socio s USING(codigo_socio) LEFT JOIN entrenador e USING(id_entrenador)) "
                +"SELECT p.*,(SELECT count(*) FROM filtrados) total FROM (VALUES(1)) x(n) LEFT JOIN pagina p ON true "
                +"ORDER BY p.fecha_asignacion DESC NULLS LAST,p.id_rutina DESC";
        try(Connection c=conexion();PreparedStatement ps=c.prepareStatement(sql)){
            int i=1;ps.setQueryTimeout(15);if(texto)ps.setString(i++,filtro);ps.setInt(i++,tamanio);ps.setLong(i,(long)pagina*tamanio);
            long total=0;List<Fila> out=new ArrayList<>();List<Object[]> rutinas=new ArrayList<>();
            try(ResultSet rs=ps.executeQuery()){while(rs.next()){total=rs.getLong("total");if(rs.getObject("id_rutina")!=null)rutinas.add(new Object[]{rs.getInt("id_rutina"),rs.getString("codigo_socio"),rs.getString("socio"),
                    rs.getString("nombre"),rs.getString("entrenador"),rs.getObject("fecha_asignacion",LocalDate.class)});}}
            Map<Integer,List<Ejercicio>> porRutina=ejerciciosDePagina(c,rutinas);
            for(Object[] r:rutinas){int id=(Integer)r[0];out.add(new Fila(id,(String)r[1],(String)r[2],(String)r[3],(String)r[4],(LocalDate)r[5],porRutina.getOrDefault(id,List.of())));}
            return new PageResult<>(out,total,pagina,tamanio);
        }catch(SQLException ex){throw fallo(ex);}
    }
    private Map<Integer,List<Ejercicio>> ejerciciosDePagina(Connection c,List<Object[]> rutinas) throws SQLException {
        Map<Integer,List<Ejercicio>> porRutina=new HashMap<>();
        if(rutinas.isEmpty())return porRutina;
        String placeholders=String.join(",",java.util.Collections.nCopies(rutinas.size(),"?"));
        String sql="SELECT re.id_rutina,e.id_ejercicio,e.nombre,e.series,e.repeticiones,e.descanso_segundos,e.grupo_muscular "
                +"FROM rutina_ejercicio re JOIN ejercicio e USING(id_ejercicio) WHERE re.id_rutina IN ("+placeholders+") ORDER BY re.id_rutina,re.orden";
        try(PreparedStatement ps=c.prepareStatement(sql)){
            for(int i=0;i<rutinas.size();i++)ps.setInt(i+1,(Integer)rutinas.get(i)[0]);
            try(ResultSet rs=ps.executeQuery()){while(rs.next())porRutina.computeIfAbsent(rs.getInt(1),k->new ArrayList<>())
                    .add(new Ejercicio(rs.getInt(2),rs.getString(3),rs.getInt(4),rs.getInt(5),rs.getInt(6),rs.getString(7)));}
        }
        return porRutina;
    }
    public List<EntrenadorInfo> entrenadores(){try(Connection c=conexion();PreparedStatement ps=c.prepareStatement("SELECT id_entrenador,nombre||' '||apellido FROM entrenador WHERE COALESCE(activo,false) ORDER BY apellido,nombre");ResultSet rs=ps.executeQuery()){
        List<EntrenadorInfo> out=new ArrayList<>();while(rs.next())out.add(new EntrenadorInfo(rs.getInt(1),rs.getString(2)));return out;
    }catch(SQLException ex){throw fallo(ex);}}
    public List<EjercicioInfo> catalogo(){try(Connection c=conexion();PreparedStatement ps=c.prepareStatement("SELECT id_ejercicio,nombre,series,repeticiones,descanso_segundos,grupo_muscular FROM ejercicio ORDER BY grupo_muscular,nombre");ResultSet rs=ps.executeQuery()){
        List<EjercicioInfo> out=new ArrayList<>();while(rs.next())out.add(new EjercicioInfo(new Ejercicio(rs.getInt(1),rs.getString(2),rs.getInt(3),rs.getInt(4),rs.getInt(5),rs.getString(6))));return out;
    }catch(SQLException ex){throw fallo(ex);}}
    public boolean guardar(int id,String codigo,String nombre,int entrenador,LocalDate fecha,List<Integer> ejercicios,int usuario){
        try(Connection c=conexion()){
            c.setAutoCommit(false);
            try(PreparedStatement socio=c.prepareStatement("SELECT 1 FROM socio WHERE codigo_socio=? AND activo FOR UPDATE")){
                socio.setString(1,codigo);try(ResultSet rs=socio.executeQuery()){if(!rs.next())throw new IllegalArgumentException("El socio no existe o está inactivo.");}
            }
            if(entrenador>0)try(PreparedStatement coach=c.prepareStatement("SELECT 1 FROM entrenador WHERE id_entrenador=? AND COALESCE(activo,false)")){
                coach.setInt(1,entrenador);try(ResultSet rs=coach.executeQuery()){if(!rs.next())throw new IllegalArgumentException("El entrenador no existe o está inactivo.");}
            }
            int rutina=id;
            if(id<=0){try(PreparedStatement ps=c.prepareStatement("INSERT INTO rutina(codigo_socio,nombre,fecha_asignacion,id_entrenador) VALUES(?,?,?,?) RETURNING id_rutina")){
                ps.setString(1,codigo);ps.setString(2,nombre);ps.setObject(3,fecha);if(entrenador>0)ps.setInt(4,entrenador);else ps.setNull(4,Types.INTEGER);
                try(ResultSet rs=ps.executeQuery()){rs.next();rutina=rs.getInt(1);}
            }}else{try(PreparedStatement ps=c.prepareStatement("UPDATE rutina SET codigo_socio=?,nombre=?,fecha_asignacion=?,id_entrenador=? WHERE id_rutina=?")){
                ps.setString(1,codigo);ps.setString(2,nombre);ps.setObject(3,fecha);if(entrenador>0)ps.setInt(4,entrenador);else ps.setNull(4,Types.INTEGER);ps.setInt(5,id);
                if(ps.executeUpdate()!=1){c.rollback();return false;}
            }}
            try(PreparedStatement del=c.prepareStatement("DELETE FROM rutina_ejercicio WHERE id_rutina=?")){del.setInt(1,rutina);del.executeUpdate();}
            try(PreparedStatement add=c.prepareStatement("INSERT INTO rutina_ejercicio(id_rutina,id_ejercicio,orden) VALUES(?,?,?)")){
                for(int n=0;n<ejercicios.size();n++){add.setInt(1,rutina);add.setInt(2,ejercicios.get(n));add.setInt(3,n+1);add.addBatch();}
                add.executeBatch();
            }
            AuditoriaDAO.insertar(c,usuario,id<=0?"CREAR_RUTINA":"ACTUALIZAR_RUTINA",nombre+" · "+codigo);
            c.commit();return true;
        }catch(SQLException ex){throw fallo(ex);}
    }
    public boolean crearEjercicio(Ejercicio ejercicio){
        String sql="INSERT INTO ejercicio(nombre,series,repeticiones,descanso_segundos,grupo_muscular) VALUES(?,?,?,?,?) RETURNING id_ejercicio";
        try(Connection c=conexion()){
            c.setAutoCommit(false);
            try(PreparedStatement ps=c.prepareStatement(sql)){
                ps.setString(1,ejercicio.getNombre());ps.setInt(2,ejercicio.getSeries());ps.setInt(3,ejercicio.getRepeticiones());ps.setInt(4,ejercicio.getDescansoSegundos());ps.setString(5,ejercicio.getGrupoMuscular());
                try(ResultSet rs=ps.executeQuery()){if(!rs.next()){c.rollback();return false;}}
            }
            AuditoriaDAO.insertar(c,AuditoriaService.getInstance().getUsuarioActual(),"CREAR_EJERCICIO",ejercicio.getNombre());
            c.commit();return true;
        }catch(SQLException ex){throw fallo(ex);}
    }
    public boolean eliminar(int id,int usuario){
        try(Connection c=conexion()){c.setAutoCommit(false);try(PreparedStatement ps=c.prepareStatement("DELETE FROM rutina WHERE id_rutina=?")){ps.setInt(1,id);if(ps.executeUpdate()!=1){c.rollback();return false;}}
            AuditoriaDAO.insertar(c,usuario,"ELIMINAR_RUTINA","Rutina "+id);c.commit();return true;
        }catch(SQLException ex){throw fallo(ex);}
    }
    private Connection conexion() throws SQLException {Connection c=ConexionBD.conectar();if(c==null)throw new SQLException("Conexión no disponible","08001");return c;}
    private IllegalStateException fallo(SQLException ex){return new IllegalStateException("No se pudo consultar o guardar la rutina. Verifica los datos y la conexión.",ex);}
}
