package domain;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import db.GestorBD;

public class Restaurante {

	private GestorBD gestorBD;
	private List<Mesa> mesas = new ArrayList<>();
	private List<Cliente> clientes = new ArrayList<>();
	private List<Reserva> reservas = new ArrayList<>();
	private List<Pedido> pedidos = new ArrayList<>();

	public Restaurante() throws SQLException {
		gestorBD = new GestorBD();
		gestorBD.crearBD();
		inicializarDatos();
		cargarDatos();
	}

	private void inicializarDatos() throws SQLException {
		if (gestorBD.cargarMesas().isEmpty()) {
			int[] capacidades = { 2, 4, 4, 4, 6, 4, 2, 4, 8 };
			for (int i = 0; i < capacidades.length; i++) {
				int x = 30 + (i % 3) * 110;
				int y = 30 + (i / 3) * 90;
				gestorBD.insertarMesa(new Mesa(i + 1, capacidades[i], x, y));
			}
		}

		if (gestorBD.cargarClientes().isEmpty()) {
			gestorBD.insertarCliente(new Cliente("Ane Etxeberria", "611204118"));
			gestorBD.insertarCliente(new Cliente("Mikel Arana", "655771900"));
			gestorBD.insertarCliente(new Cliente("Laura Sanchez", "688123456"));
			gestorBD.insertarCliente(new Cliente("Jon Zubizarreta", "699310482"));
		}

		List<Mesa> mesasBD = gestorBD.cargarMesas();
		List<Cliente> clientesBD = gestorBD.cargarClientes();
		if (gestorBD.cargarReservas().isEmpty() && !mesasBD.isEmpty() && !clientesBD.isEmpty()) {
			Cliente ane = buscarCliente(clientesBD, "611204118");
			Cliente mikel = buscarCliente(clientesBD, "655771900");
			Cliente laura = buscarCliente(clientesBD, "688123456");
			Cliente jon = buscarCliente(clientesBD, "699310482");
			if (ane != null && mikel != null && laura != null && jon != null && mesasBD.size() >= 9) {
				Reserva r1 = new Reserva(ane, LocalDate.now(), "13:30", 2, mesasBD.get(0));
				r1.setEstado(EstadoReserva.SENTADA);
				gestorBD.insertarReserva(r1);
				gestorBD.insertarReserva(new Reserva(mikel, LocalDate.now(), "14:00", 4, mesasBD.get(3)));
				gestorBD.insertarReserva(new Reserva(laura, LocalDate.now(), "21:00", 7, mesasBD.get(8)));
				gestorBD.insertarReserva(new Reserva(jon, LocalDate.now(), "21:30", 3, mesasBD.get(1)));
			} else {
				Mesa mesa = mesasBD.get(0);
				int personas = Math.min(2, mesa.getCapacidad());
				gestorBD.insertarReserva(new Reserva(clientesBD.get(0), LocalDate.now(), "13:30", personas, mesa));
			}
		}

		if (gestorBD.cargarPedidos().isEmpty()) {
			gestorBD.insertarPedido(new Pedido(mesasBD.get(0), "Ensalada, Risotto"));
		}
	}

	private Cliente buscarCliente(List<Cliente> lista, String telefono) {
		for (Cliente cliente : lista) {
			if (cliente.getTelefono().equals(telefono)) {
				return cliente;
			}
		}
		return null;
	}

	private void cargarDatos() throws SQLException {
		mesas = gestorBD.cargarMesas();
		clientes = gestorBD.cargarClientes();
		reservas = gestorBD.cargarReservas();
		pedidos = gestorBD.cargarPedidos();
	}

	public List<Mesa> getMesas() {
		return mesas;
	}

	public List<Cliente> getClientes() {
		return clientes;
	}

	public List<Reserva> getReservas() {
		return reservas;
	}

	public List<Pedido> getPedidos() {
		return pedidos;
	}

	public List<Cliente> buscarClientes(String texto) throws SQLException {
		return gestorBD.buscarClientes(texto);
	}

	public List<Reserva> getReservasDelDia(LocalDate fecha) {
		List<Reserva> resultado = new ArrayList<>();
		for (Reserva reserva : reservas) {
			if (reserva.getFecha().equals(fecha)) {
				resultado.add(reserva);
			}
		}
		return resultado;
	}

	public Reserva getReservaDeMesa(Mesa mesa, LocalDate fecha) {
		for (Reserva reserva : getReservasDelDia(fecha)) {
			if (reserva.getMesa().getNumero() == mesa.getNumero()
					&& reserva.getEstado() != EstadoReserva.NO_PRESENTADA) {
				return reserva;
			}
		}
		return null;
	}

	public String getEstadoMesa(Mesa mesa, LocalDate fecha) {
		Reserva reserva = getReservaDeMesa(mesa, fecha);
		if (reserva == null) {
			return "LIBRE";
		} else if (reserva.getEstado() == EstadoReserva.SENTADA) {
			return "OCUPADA";
		}
		return "RESERVADA";
	}

	public boolean estaReservada(Mesa mesa, LocalDate fecha, String hora) {
		for (Reserva reserva : getReservasDelDia(fecha)) {
			if (reserva.getMesa().getNumero() == mesa.getNumero() && reserva.getHora().equals(hora)) {
				return true;
			}
		}
		return false;
	}

	public Cliente buscarCliente(String telefono) {
		return buscarCliente(clientes, telefono);
	}

	public void anadirCliente(Cliente cliente) throws SQLException {
		gestorBD.insertarCliente(cliente);
		cargarDatos();
	}

	public void modificarCliente(String telefonoAnterior, Cliente cliente) throws SQLException {
		if (!gestorBD.actualizarCliente(telefonoAnterior, cliente)) {
			throw new SQLException("No se encontro el cliente");
		}
		cargarDatos();
	}

	public void borrarCliente(String telefono) throws SQLException {
		if (!gestorBD.borrarCliente(telefono)) {
			throw new SQLException("No se encontro el cliente");
		}
		cargarDatos();
	}

	public void anadirReserva(Reserva reserva) throws SQLException {
		gestorBD.insertarReserva(reserva);
		cargarDatos();
	}

	public void borrarReserva(Reserva reserva) throws SQLException {
		if (!gestorBD.borrarReserva(reserva)) {
			throw new SQLException("No se encontro la reserva");
		}
		cargarDatos();
	}

	public void actualizarEstadoReserva(Reserva reserva, EstadoReserva estado) throws SQLException {
		EstadoReserva anterior = reserva.getEstado();
		reserva.setEstado(estado);
		try {
			if (!gestorBD.actualizarReserva(reserva)) {
				throw new SQLException("No se encontro la reserva");
			}
			cargarDatos();
		} catch (SQLException e) {
			reserva.setEstado(anterior);
			throw e;
		}
	}

	public void anadirPedido(Pedido pedido) throws SQLException {
		gestorBD.insertarPedido(pedido);
		cargarDatos();
	}

	public void actualizarEstadoPedido(Pedido pedido, String estado) throws SQLException {
		String anterior = pedido.getEstado();
		pedido.setEstado(estado);
		try {
			if (!gestorBD.actualizarPedido(pedido)) {
				throw new SQLException("No se encontro el pedido");
			}
			cargarDatos();
		} catch (SQLException e) {
			pedido.setEstado(anterior);
			throw e;
		}
	}

	public void borrarPedido(Pedido pedido) throws SQLException {
		if (!gestorBD.borrarPedido(pedido)) {
			throw new SQLException("No se encontro el pedido");
		}
		cargarDatos();
	}
}

//IAG (herramientas: Claude y ChatGPT): nos ayudaron a planificar y estructurar los ficheros y a decidir qué métodos usar en cada parte.
//SIN-CAMBIOS
