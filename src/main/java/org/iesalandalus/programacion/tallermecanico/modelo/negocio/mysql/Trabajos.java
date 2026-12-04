package org.iesalandalus.programacion.tallermecanico.modelo.negocio.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.*;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.ITrabajos;

import java.sql.*;
import java.sql.Date;
import java.time.LocalDate;

import java.util.*;
import java.util.EnumMap;

public class Trabajos implements ITrabajos {
    private static Trabajos instancia;
    private Connection conexion;

    protected static Trabajos getInstancia() {
        if(instancia == null){
            instancia = new Trabajos();
        }
        return instancia;
    }

    private Trabajos() {
    }

    @Override
    public void comenzar() {
        conexion = MySQL.getConexion();
    }

    @Override
    public void terminar() {
        MySQL.cerrarConexion();
    }

    @Override
    public List<Trabajo> get() {
        List<Trabajo> trabajos = new ArrayList<>();
        String sql = "SELECT cliente, vehiculo, fechaInicio, fechaFin, tipo, horas, precioMaterial FROM trabajos";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet filas = sentencia.executeQuery()) {

            while (filas.next()) {
                trabajos.add(leerTrabajo(filas));
            }

        } catch (SQLException e) {
            throw new IllegalStateException("No se ha podido acceder a la lista de trabajo en la base de datos: " + e.getMessage());
        } catch (TallerMecanicoExcepcion e) {
            throw new IllegalStateException("Los datos del trabajo guardados en la base de datos no son válidos: " + e.getMessage());
        }
        return trabajos;
    }

    @Override
    public List<Trabajo> get(Cliente cliente) {
        Objects.requireNonNull(cliente, "No se pueden buscar los trabajos de un cliente nulo.");

        List<Trabajo> trabajos = new ArrayList<>();
        String sql = "SELECT cliente, vehiculo, fechaInicio, fechaFin, tipo, horas, precioMaterial "
                + "FROM trabajos WHERE cliente = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, cliente.getDni());
            try (ResultSet filas = sentencia.executeQuery()) {
                while (filas.next()) {
                    trabajos.add(leerTrabajo(filas));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se han podido obtener de la base de datos los trabajos del cliente: " + e.getMessage());
        } catch (TallerMecanicoExcepcion e) {
            throw new IllegalStateException("Los datos de los trabajos del cliente guardados en la base de datos no son válidos: " + e.getMessage());
        }
        return trabajos;
    }

    @Override
    public List<Trabajo> get(Vehiculo vehiculo) {
        Objects.requireNonNull(vehiculo, "No se pueden buscar los trabajos de un vehículo nulo.");

        List<Trabajo> trabajos = new ArrayList<>();
        String sql = "SELECT cliente, vehiculo, fechaInicio, fechaFin, tipo, horas, precioMaterial "
                + "FROM trabajos WHERE vehiculo = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, vehiculo.matricula());
            try (ResultSet filas = sentencia.executeQuery()) {
                while (filas.next()) {
                    trabajos.add(leerTrabajo(filas));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se han podido obtener de la base de datos los trabajos del vehículo: " + e.getMessage());
        } catch (TallerMecanicoExcepcion e) {
            throw new IllegalStateException("Los datos de los trabajos del vehículo guardados en la base de datos no son válidos: " + e.getMessage());
        }
        return trabajos;
    }

    @Override
    public Map<TipoTrabajo, Integer> getEstadisticasMensuales(LocalDate mes) {
        Objects.requireNonNull(mes, "El mes no puede ser nulo.");

        Map<TipoTrabajo, Integer> estadisticas = inicializarEstadisticas();
        for (Trabajo trabajo : get()) {
            LocalDate fecha = trabajo.getFechaInicio();
            if (fecha.getMonthValue() == mes.getMonthValue() && fecha.getYear() == mes.getYear()) {
                TipoTrabajo tipoTrabajo = TipoTrabajo.get(trabajo);
                estadisticas.put(tipoTrabajo, estadisticas.get(tipoTrabajo) + 1);
            }
        }
        return estadisticas;
    }

    // Crea el mapa con todos los tipos de trabajo a cero
    private Map<TipoTrabajo, Integer> inicializarEstadisticas() {
        Map<TipoTrabajo, Integer> estadisticas = new EnumMap<>(TipoTrabajo.class);
        for (TipoTrabajo tipoTrabajo : TipoTrabajo.values()) {
            estadisticas.put(tipoTrabajo, 0);
        }
        return estadisticas;
    }

    @Override
    public void insertar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No se puede insertar un trabajo nulo.");

        // Comprobamos las reglas del taller antes de insertar
        comprobarTrabajo(trabajo.getCliente(), trabajo.getVehiculo(), trabajo.getFechaInicio());

        String sql = "INSERT INTO trabajos (cliente, vehiculo, fechaInicio, fechaFin, tipo, horas, precioMaterial) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, trabajo.getCliente().getDni());
            sentencia.setString(2, trabajo.getVehiculo().matricula());
            sentencia.setDate(3, Date.valueOf(trabajo.getFechaInicio()));

            // La fecha de fin puede no existir: en ese caso se guarda NULL
            if (trabajo.getFechaFin() == null) {
                sentencia.setNull(4, Types.DATE);
            } else {
                sentencia.setDate(4, Date.valueOf(trabajo.getFechaFin()));
            }

            sentencia.setString(5, TipoTrabajo.get(trabajo).toString());
            sentencia.setInt(6, trabajo.getHoras());

            // El precio del material solo existe en los trabajos mecánicos
            if (trabajo instanceof Mecanico mecanico) {
                sentencia.setFloat(7, mecanico.getPrecioMaterial());
            } else {
                sentencia.setNull(7, Types.FLOAT);
            }

            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido insertar el trabajo en la base de datos: " + e.getMessage());
        }
    }

    // Comprueba que el nuevo trabajo no choque con los ya existentes
    private void comprobarTrabajo(Cliente cliente, Vehiculo vehiculo, LocalDate fechaInicio) throws TallerMecanicoExcepcion {
        for (Trabajo trabajo : get()) {
            if (!trabajo.estaCerrado()) {
                if (trabajo.getCliente().equals(cliente)) {
                    throw new TallerMecanicoExcepcion("El cliente tiene otro trabajo en curso.");
                }
                if (trabajo.getVehiculo().equals(vehiculo)) {
                    throw new TallerMecanicoExcepcion("El vehículo está actualmente en el taller.");
                }
            } else {
                if (trabajo.getCliente().equals(cliente) && !fechaInicio.isAfter(trabajo.getFechaFin())) {
                    throw new TallerMecanicoExcepcion("El cliente tiene otro trabajo posterior.");
                }
                if (trabajo.getVehiculo().equals(vehiculo) && !fechaInicio.isAfter(trabajo.getFechaFin())) {
                    throw new TallerMecanicoExcepcion("El vehículo tiene otro trabajo posterior.");
                }
            }
        }
    }

    // Busca el trabajo abierto (sin cerrar) de un vehículo
    private Trabajo getTrabajoAbierto(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(vehiculo, "No puedo operar sobre un vehículo nulo.");
        for (Trabajo trabajo : get(vehiculo)) {
            if (!trabajo.estaCerrado()) {
                return trabajo;
            }
        }
        throw new TallerMecanicoExcepcion("No existe ningún trabajo abierto para dicho vehículo.");
    }

    @Override
    public Trabajo anadirHoras(Trabajo trabajo, int horas) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No puedo añadir horas a un trabajo nulo.");

        Trabajo trabajoEncontrado = getTrabajoAbierto(trabajo.getVehiculo());
        trabajoEncontrado.anadirHoras(horas);

        String sql = "UPDATE trabajos SET horas = ? WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, trabajoEncontrado.getHoras());
            sentencia.setString(2, trabajoEncontrado.getCliente().getDni());
            sentencia.setString(3, trabajoEncontrado.getVehiculo().matricula());
            sentencia.setDate(4, Date.valueOf(trabajoEncontrado.getFechaInicio()));
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se han podido guardar las horas del trabajo: " + e.getMessage());
        }
        return trabajoEncontrado;
    }

    @Override
    public Trabajo anadirPrecioMaterial(Trabajo trabajo, float precioMaterial) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No puedo añadir precio del material a un trabajo nulo.");

        Trabajo trabajoEncontrado = getTrabajoAbierto(trabajo.getVehiculo());
        if (trabajoEncontrado instanceof Mecanico mecanico) {
            mecanico.anadirPrecioMaterial(precioMaterial);

            String sql = "UPDATE trabajos SET precioMaterial = ? WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";
            try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                sentencia.setFloat(1, mecanico.getPrecioMaterial());
                sentencia.setString(2, mecanico.getCliente().getDni());
                sentencia.setString(3, mecanico.getVehiculo().matricula());
                sentencia.setDate(4, Date.valueOf(mecanico.getFechaInicio()));
                sentencia.executeUpdate();
            } catch (SQLException e) {
                throw new TallerMecanicoExcepcion("No se ha podido guardar el precio del material: " + e.getMessage());
            }
        } else {
            throw new TallerMecanicoExcepcion("No se puede añadir precio al material para este tipo de trabajos.");
        }
        return trabajoEncontrado;
    }

    @Override
    public Trabajo cerrar(Trabajo trabajo, LocalDate fechaFin) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No puedo cerrar un trabajo nulo.");

        Trabajo trabajoEncontrado = getTrabajoAbierto(trabajo.getVehiculo());
        trabajoEncontrado.cerrar(fechaFin);

        String sql = "UPDATE trabajos SET fechaFin = ? WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setDate(1, Date.valueOf(trabajoEncontrado.getFechaFin()));
            sentencia.setString(2, trabajoEncontrado.getCliente().getDni());
            sentencia.setString(3, trabajoEncontrado.getVehiculo().matricula());
            sentencia.setDate(4, Date.valueOf(trabajoEncontrado.getFechaInicio()));
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido cerrar el trabajo: " + e.getMessage());
        }
        return trabajoEncontrado;
    }

    @Override
    public Trabajo buscar(Trabajo trabajo) {
        Objects.requireNonNull(trabajo, "No se puede buscar un trabajo nulo.");

        String sql = "SELECT cliente, vehiculo, fechaInicio, fechaFin, tipo, horas, precioMaterial "
                + "FROM trabajos WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, trabajo.getCliente().getDni());
            sentencia.setString(2, trabajo.getVehiculo().matricula());
            sentencia.setDate(3, Date.valueOf(trabajo.getFechaInicio()));

            try (ResultSet filas = sentencia.executeQuery()) {
                if (filas.next()) {
                    return leerTrabajo(filas);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se ha podido buscar el trabajo en la base de datos: " + e.getMessage());
        } catch (TallerMecanicoExcepcion e) {
            throw new IllegalStateException("Los datos del trabajo guardados en la base de datos no son válidos: " + e.getMessage());
        }
        return null;
    }

    @Override
    public void borrar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No se puede borrar un trabajo nulo.");

        if (buscar(trabajo) == null) {
            throw new TallerMecanicoExcepcion("No existe ningún trabajo igual.");
        }

        String sql = "DELETE FROM trabajos WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, trabajo.getCliente().getDni());
            sentencia.setString(2, trabajo.getVehiculo().matricula());
            sentencia.setDate(3, Date.valueOf(trabajo.getFechaInicio()));
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido borrar el trabajo de la base de datos: " + e.getMessage());
        }
    }

    // Convierte la fila actual del ResultSet en un Trabajo
    private Trabajo leerTrabajo(ResultSet filas) throws SQLException, TallerMecanicoExcepcion {
        // 1. Cliente y vehículo completos, buscándolos con DNI y matrícula
        Cliente cliente = Clientes.getInstancia().buscar(Cliente.get(filas.getString("cliente")));
        Vehiculo vehiculo = Vehiculos.getInstancia().buscar(Vehiculo.get(filas.getString("vehiculo")));

        // 2. Fecha de inicio
        LocalDate fechaInicio = filas.getDate("fechaInicio").toLocalDate();

        // 3. Crear Revision o Mecanico según la columna tipo
        Trabajo trabajo;
        String tipo = filas.getString("tipo");
        if (tipo.equals(TipoTrabajo.REVISION.toString())) {
            trabajo = new Revision(cliente, vehiculo, fechaInicio);
        } else {
            trabajo = new Mecanico(cliente, vehiculo, fechaInicio);
        }

        // 4. Completar los datos, EN ESTE ORDEN
        int horas = filas.getInt("horas");
        if(horas > 0){
            trabajo.anadirHoras(horas);
        }
        if(trabajo instanceof Mecanico){
            float precioMaterial = filas.getFloat("precioMaterial");
            if(precioMaterial > 0){
                ((Mecanico) trabajo).anadirPrecioMaterial(precioMaterial);
            }
        }

        Date fechaFin = filas.getDate("fechaFin");
        if (fechaFin != null) {
            trabajo.cerrar(fechaFin.toLocalDate());
        }
        return trabajo;
    }
}
