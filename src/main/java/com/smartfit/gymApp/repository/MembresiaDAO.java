package com.smartfit.gymApp.repository;

import com.smartfit.gymApp.config.ConexionBD;
import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@org.springframework.stereotype.Repository
public class MembresiaDAO {
    public record PlanInfo(int id, String nombre, int duracionMeses, java.math.BigDecimal precio) {
        @Override public String toString() { return nombre + " · " + duracionMeses + " mes(es) · S/ " + precio; }
    }
    public record Fila(int id, String codigoSocio, String socio, String plan, LocalDate inicio,
                       LocalDate fin, String estado, java.math.BigDecimal precio) {}

    public List<PlanInfo> planes() {
        String sql="SELECT id_plan,nombre,duracion_meses,precio FROM plan ORDER BY duracion_meses,nombre";
        try(Connection c=conexion();PreparedStatement ps=c.prepareStatement(sql);ResultSet rs=ps.executeQuery()) {
            List<PlanInfo> out=new ArrayList<>();
            while(rs.next())out.add(new PlanInfo(rs.getInt(1),rs.getString(2),rs.getInt(3),rs.getBigDecimal(4)));
            return out;
        }catch(SQLException ex){throw fallo(ex);}
    }

    public boolean crearPlan(String nombre,String descripcion,int meses,java.math.BigDecimal precio,int usuario) {
        try(Connection c=conexion()) {
            c.setAutoCommit(false);
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO plan(nombre,descripcion,duracion_meses,precio) VALUES(?,?,?,?)")){
                ps.setString(1,nombre);ps.setString(2,descripcion);ps.setInt(3,meses);ps.setBigDecimal(4,precio);
                if(ps.executeUpdate()!=1){c.rollback();return false;}
            }
            AuditoriaDAO.insertar(c,usuario,"CREAR_PLAN",nombre+" · "+meses+" meses");
            c.commit();return true;
        }catch(SQLException ex){throw fallo(ex);}
    }

    /** La vigencia (estado_actual) se calcula con la fecha de Lima; en la tabla solo se guarda ACTIVA o CANCELADA. */
    private static String estadoActual(String alias) {
        return "CASE WHEN "+alias+".estado='CANCELADA' THEN 'CANCELADA' WHEN "+alias+".fecha_fin<? THEN 'VENCIDA' "
                +"WHEN "+alias+".fecha_fin<=?::date+7 THEN 'POR_VENCER' ELSE 'ACTIVA' END";
    }

    public PageResult<Fila> buscarPagina(String buscar,int pagina,int tamanio) {
        if(pagina<0||tamanio<1||tamanio>200)throw new IllegalArgumentException("Página o cantidad de registros no válida.");
        LocalDate hoy=LocalDate.now(ZoneId.of("America/Lima"));
        String filtro=buscar==null?"":buscar.trim().toLowerCase(Locale.ROOT);
        // RF08: buscar un estado se traduce a un rango sobre fecha_fin, que usa el índice
        // en vez de calcular la vigencia de todas las membresías.
        String porEstado=switch(filtro.replace(' ','_')){
            case "por_vencer"->"m.estado<>'CANCELADA' AND m.fecha_fin BETWEEN ?::date AND ?::date+7";
            case "vencida","vencidas"->"m.estado<>'CANCELADA' AND m.fecha_fin<?::date AND ?::date IS NOT NULL";
            case "cancelada","canceladas"->"m.estado='CANCELADA' AND ?::date IS NOT NULL AND ?::date IS NOT NULL";
            default->null;
        };
        if(porEstado!=null)filtro="";
        boolean texto=!filtro.isEmpty();
        // Sin texto se cuenta sobre membresia sola; socio y plan se unen solo para las filas de la página.
        // Con texto el filtro necesita el nombre del socio y del plan, por eso se une antes de filtrar.
        String sql="WITH filtrados AS NOT MATERIALIZED (SELECT m.id_membresia,m.codigo_socio,m.id_plan,m.fecha_inicio,m.fecha_fin,m.estado FROM membresia m"
                +(porEstado!=null?" WHERE "+porEstado:"")
                +(texto?" JOIN socio s USING(codigo_socio) JOIN plan p USING(id_plan) WHERE POSITION(? IN LOWER(CONCAT_WS(' ',m.codigo_socio,"
                        +"s.nombre||' '||s.apellido,p.nombre,"+estadoActual("m")+")))>0":"")
                +"), pagina AS (SELECT f.id_membresia,f.codigo_socio,s.nombre||' '||s.apellido socio,p.nombre plan,f.fecha_inicio,f.fecha_fin,"
                +estadoActual("f")+" estado_actual,p.precio "
                +"FROM (SELECT * FROM filtrados ORDER BY fecha_inicio DESC,id_membresia DESC LIMIT ? OFFSET ?) f "
                +"JOIN socio s USING(codigo_socio) JOIN plan p USING(id_plan)) "
                +"SELECT p.*,(SELECT count(*) FROM filtrados) total FROM (VALUES(1)) a(n) LEFT JOIN pagina p ON true "
                +"ORDER BY p.fecha_inicio DESC NULLS LAST,p.id_membresia DESC";
        try(Connection c=conexion();PreparedStatement ps=c.prepareStatement(sql)) {
            int i=1;ps.setQueryTimeout(15);
            if(porEstado!=null){ps.setObject(i++,hoy);ps.setObject(i++,hoy);}
            if(texto){ps.setString(i++,filtro);ps.setObject(i++,hoy);ps.setObject(i++,hoy);}
            ps.setObject(i++,hoy);ps.setObject(i++,hoy);ps.setInt(i++,tamanio);ps.setLong(i,(long)pagina*tamanio);
            List<Fila> out=new ArrayList<>();long total=0;
            try(ResultSet rs=ps.executeQuery()){while(rs.next()){total=rs.getLong("total");if(rs.getObject("id_membresia")!=null)out.add(new Fila(rs.getInt("id_membresia"),
                    rs.getString("codigo_socio"),rs.getString("socio"),rs.getString("plan"),rs.getObject("fecha_inicio",LocalDate.class),
                    rs.getObject("fecha_fin",LocalDate.class),rs.getString("estado_actual"),rs.getBigDecimal("precio")));}}
            return new PageResult<>(out,total,pagina,tamanio);
        }catch(SQLException ex){throw fallo(ex);}
    }

    public boolean crear(String codigo,int idPlan,LocalDate inicio,String metodoPago,int usuario) {
        String sql="SELECT duracion_meses,precio FROM plan WHERE id_plan=?";
        try(Connection c=conexion()) {
            c.setAutoCommit(false);
            try(PreparedStatement socio=c.prepareStatement("SELECT activo FROM socio WHERE codigo_socio=? FOR UPDATE")) {
                socio.setString(1,codigo);
                try(ResultSet rs=socio.executeQuery()){if(!rs.next()||!rs.getBoolean(1))throw new IllegalArgumentException("El socio no existe o está inactivo.");}
            }
            int meses;java.math.BigDecimal precio;
            try(PreparedStatement ps=c.prepareStatement(sql)){ps.setInt(1,idPlan);try(ResultSet rs=ps.executeQuery()){
                if(!rs.next())throw new IllegalArgumentException("Selecciona un plan válido.");meses=rs.getInt(1);precio=rs.getBigDecimal(2);}}
            try(PreparedStatement ps=c.prepareStatement("SELECT 1 FROM membresia WHERE codigo_socio=? AND estado<>'CANCELADA' AND daterange(fecha_inicio,fecha_fin,'[]') && daterange(?,?,'[]') LIMIT 1")){
                ps.setString(1,codigo);ps.setObject(2,inicio);ps.setObject(3,inicio.plusMonths(meses).minusDays(1));
                try(ResultSet rs=ps.executeQuery()){if(rs.next())throw new IllegalArgumentException("El socio ya tiene una membresía vigente en esas fechas.");}
            }
            int id;
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO membresia(codigo_socio,id_plan,fecha_inicio,fecha_fin,estado) VALUES(?,?,?,?,'ACTIVA') RETURNING id_membresia")){
                ps.setString(1,codigo);ps.setInt(2,idPlan);ps.setObject(3,inicio);ps.setObject(4,inicio.plusMonths(meses).minusDays(1));
                try(ResultSet rs=ps.executeQuery()){rs.next();id=rs.getInt(1);}
            }
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO pago(id_membresia,monto,fecha_pago,metodo_pago) VALUES(?,?,?,?)")){
                ps.setInt(1,id);ps.setBigDecimal(2,precio);ps.setObject(3,LocalDate.now(ZoneId.of("America/Lima")));ps.setString(4,metodoPago);ps.executeUpdate();
            }
            AuditoriaDAO.insertar(c,usuario,"CREAR_MEMBRESIA",codigo+" · plan "+idPlan);
            c.commit();return true;
        }catch(SQLException ex){throw fallo(ex);}
    }

    public boolean cancelar(int id,int usuario) {
        try(Connection c=conexion()) {
            c.setAutoCommit(false);
            try(PreparedStatement ps=c.prepareStatement("UPDATE membresia SET estado='CANCELADA' WHERE id_membresia=? AND estado<>'CANCELADA'")){
                ps.setInt(1,id);if(ps.executeUpdate()!=1){c.rollback();return false;}
            }
            AuditoriaDAO.insertar(c,usuario,"CANCELAR_MEMBRESIA","Membresía "+id);
            c.commit();return true;
        }catch(SQLException ex){throw fallo(ex);}
    }
    private Connection conexion() throws SQLException {Connection c=ConexionBD.conectar();if(c==null)throw new SQLException("Conexión no disponible","08001");return c;}
    private IllegalStateException fallo(SQLException ex){return new IllegalStateException("No se pudo consultar o guardar la membresía. Verifica los datos y la conexión.",ex);}
}
