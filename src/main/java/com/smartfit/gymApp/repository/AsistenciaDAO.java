package com.smartfit.gymApp.repository;

import com.smartfit.gymApp.config.ConexionBD;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@org.springframework.stereotype.Repository
public class AsistenciaDAO {
    public record Fila(int id,String codigoSocio,String socio,LocalDate fecha,LocalTime entrada,LocalTime salida) {}

    public PageResult<Fila> buscarPagina(String buscar,LocalDate desde,LocalDate hasta,int pagina,int tamanio) {
        if(pagina<0||tamanio<1||tamanio>200||desde==null||hasta==null||desde.isAfter(hasta))
            throw new IllegalArgumentException("Rango de fechas o paginación no válida.");
        String filtro=buscar==null?"":buscar.trim().toLowerCase(Locale.ROOT);
        boolean texto=!filtro.isEmpty();
        try(Connection c=conexion()) {
            // Búsqueda selectiva: primero los socios que coinciden; si son pocos se pasan como arreglo y
            // PostgreSQL usa el índice (codigo_socio, fecha). Si coinciden muchos, conviene el semi-join.
            List<String> codigos=texto?sociosQueCoinciden(c,filtro,MAX_SOCIOS_ARREGLO+1):List.of();
            if(texto&&codigos.isEmpty())return new PageResult<>(List.of(),0,pagina,tamanio);
            boolean arreglo=texto&&codigos.size()<=MAX_SOCIOS_ARREGLO;
            // NOT MATERIALIZED: el conteo usa el índice por fecha y la página lo recorre con LIMIT.
            // El nombre del socio solo se une para las filas de la página.
            String sql="WITH filtrados AS NOT MATERIALIZED (SELECT a.id_asistencia,a.codigo_socio,a.fecha,a.hora_entrada,a.hora_salida "
                    +"FROM asistencia a WHERE a.fecha BETWEEN ? AND ?"
                    +(arreglo?" AND a.codigo_socio = ANY(?)"
                            :texto?" AND a.codigo_socio IN (SELECT s.codigo_socio FROM socio s WHERE "+COINCIDE_SOCIO+")":"")
                    +"), pagina AS (SELECT f.*,s.nombre||' '||s.apellido socio FROM (SELECT * FROM filtrados ORDER BY fecha DESC,id_asistencia DESC LIMIT ? OFFSET ?) f "
                    +"JOIN socio s USING(codigo_socio)) "
                    +"SELECT p.*,(SELECT count(*) FROM filtrados) total FROM (VALUES(1)) x(n) LEFT JOIN pagina p ON true "
                    +"ORDER BY p.fecha DESC NULLS LAST,p.id_asistencia DESC";
            try(PreparedStatement ps=c.prepareStatement(sql)) {
            int i=1;ps.setQueryTimeout(15);ps.setObject(i++,desde);ps.setObject(i++,hasta);
            if(arreglo)ps.setArray(i++,c.createArrayOf("varchar",codigos.toArray()));else if(texto)ps.setString(i++,filtro);
            ps.setInt(i++,tamanio);ps.setLong(i,(long)pagina*tamanio);long total=0;List<Fila> out=new ArrayList<>();
            try(ResultSet rs=ps.executeQuery()){while(rs.next()){total=rs.getLong("total");if(rs.getObject("id_asistencia")!=null)out.add(new Fila(rs.getInt("id_asistencia"),rs.getString("codigo_socio"),
                    rs.getString("socio"),rs.getObject("fecha",LocalDate.class),rs.getObject("hora_entrada",LocalTime.class),rs.getObject("hora_salida",LocalTime.class)));}}
            return new PageResult<>(out,total,pagina,tamanio);
            }
        }catch(SQLException ex){throw fallo(ex);}
    }

    private static final int MAX_SOCIOS_ARREGLO=2000;
    private static final String COINCIDE_SOCIO="POSITION(? IN LOWER(CONCAT_WS(' ',s.codigo_socio,s.nombre,s.apellido)))>0";

    private static List<String> sociosQueCoinciden(Connection c,String filtro,int limite) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement("SELECT s.codigo_socio FROM socio s WHERE "+COINCIDE_SOCIO+" LIMIT ?")){
            ps.setQueryTimeout(15);ps.setString(1,filtro);ps.setInt(2,limite);
            List<String> out=new ArrayList<>();try(ResultSet rs=ps.executeQuery()){while(rs.next())out.add(rs.getString(1));}return out;
        }
    }

    public boolean registrarEntrada(String codigo,int usuario) {
        try(Connection c=conexion()) {
            LocalDate hoy=LocalDate.now(ZoneId.of("America/Lima"));
            LocalTime ahora=LocalTime.now(ZoneId.of("America/Lima"));
            c.setAutoCommit(false);
            try(PreparedStatement socio=c.prepareStatement("SELECT activo FROM socio WHERE codigo_socio=? FOR UPDATE")){
                socio.setString(1,codigo);try(ResultSet rs=socio.executeQuery()){if(!rs.next()||!rs.getBoolean(1))throw new IllegalArgumentException("El socio no existe o está inactivo.");}
            }
            try(PreparedStatement ps=c.prepareStatement("SELECT 1 FROM membresia WHERE codigo_socio=? AND estado='ACTIVA' AND ? BETWEEN fecha_inicio AND fecha_fin LIMIT 1")){
                ps.setString(1,codigo);ps.setObject(2,hoy);try(ResultSet rs=ps.executeQuery()){if(!rs.next())throw new IllegalArgumentException("El socio no tiene una membresía vigente.");}
            }
            try(PreparedStatement ps=c.prepareStatement("SELECT fecha FROM asistencia WHERE codigo_socio=? AND hora_salida IS NULL LIMIT 1")){
                ps.setString(1,codigo);try(ResultSet rs=ps.executeQuery()){if(rs.next())throw new IllegalArgumentException(
                        "El socio ya tiene una entrada sin salida (del "+rs.getObject(1,LocalDate.class)+"). Registra primero su salida.");}
            }
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO asistencia(codigo_socio,fecha,hora_entrada) VALUES(?,?,?)")){
                ps.setString(1,codigo);ps.setObject(2,hoy);ps.setObject(3,ahora);ps.executeUpdate();
            }
            AuditoriaDAO.insertar(c,usuario,"REGISTRAR_ASISTENCIA",codigo);
            c.commit();return true;
        }catch(SQLException ex){throw fallo(ex);}
    }

    public boolean registrarSalida(int id,int usuario) {
        try(Connection c=conexion()) {
            c.setAutoCommit(false);String codigo;LocalTime entrada;
            try(PreparedStatement ps=c.prepareStatement("SELECT codigo_socio,hora_entrada,hora_salida FROM asistencia WHERE id_asistencia=? FOR UPDATE")){
                ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){
                    if(!rs.next()||rs.getTime(3)!=null){c.rollback();return false;}
                    codigo=rs.getString(1);entrada=rs.getObject(2,LocalTime.class);
                }
            }
            LocalTime ahora=LocalTime.now(ZoneId.of("America/Lima"));
            if(entrada.isAfter(ahora))throw new IllegalArgumentException("La salida no puede registrarse antes de la hora de entrada.");
            try(PreparedStatement ps=c.prepareStatement("UPDATE asistencia SET hora_salida=? WHERE id_asistencia=? AND hora_salida IS NULL")){
                ps.setObject(1,ahora);ps.setInt(2,id);if(ps.executeUpdate()!=1){c.rollback();return false;}
            }
            AuditoriaDAO.insertar(c,usuario,"REGISTRAR_SALIDA",codigo+" · asistencia "+id);
            c.commit();return true;
        }catch(SQLException ex){throw fallo(ex);}
    }

    /** Historial completo de un socio en orden cronológico (RF14). */
    public List<com.smartfit.gymApp.model.Asistencia> historial(String codigo) {
        String sql="SELECT id_asistencia,codigo_socio,fecha,hora_entrada,hora_salida FROM asistencia "
                +"WHERE codigo_socio=? ORDER BY fecha,hora_entrada NULLS FIRST,id_asistencia";
        try(Connection c=conexion();PreparedStatement ps=c.prepareStatement(sql)){
            ps.setQueryTimeout(15);ps.setString(1,codigo);
            List<com.smartfit.gymApp.model.Asistencia> out=new ArrayList<>();
            try(ResultSet rs=ps.executeQuery()){while(rs.next())out.add(new com.smartfit.gymApp.model.Asistencia(rs.getInt(1),rs.getString(2),
                    rs.getObject(3,LocalDate.class),rs.getObject(4,LocalTime.class),rs.getObject(5,LocalTime.class)));}
            return out;
        }catch(SQLException ex){throw fallo(ex);}
    }

    public List<String[]> sociosConMembresiaVigente() {
        LocalDate hoy=LocalDate.now(ZoneId.of("America/Lima"));
        String sql="SELECT s.codigo_socio,s.nombre||' '||s.apellido FROM socio s WHERE s.activo AND EXISTS "
                +"(SELECT 1 FROM membresia m WHERE m.codigo_socio=s.codigo_socio AND m.estado='ACTIVA' AND ? BETWEEN m.fecha_inicio AND m.fecha_fin) ORDER BY s.apellido,s.nombre";
        try(Connection c=conexion();PreparedStatement ps=c.prepareStatement(sql)){
            ps.setObject(1,hoy);try(ResultSet rs=ps.executeQuery()){
                List<String[]> out=new ArrayList<>();while(rs.next())out.add(new String[]{rs.getString(1),rs.getString(2)});return out;
            }
        }catch(SQLException ex){throw fallo(ex);}
    }
    private Connection conexion() throws SQLException {Connection c=ConexionBD.conectar();if(c==null)throw new SQLException("Conexión no disponible","08001");return c;}
    private IllegalStateException fallo(SQLException ex){return new IllegalStateException("No se pudo consultar o guardar la asistencia. Verifica la conexión.",ex);}
}
