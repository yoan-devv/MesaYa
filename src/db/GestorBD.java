package db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import domain.Cliente;
import domain.EstadoReserva;
import domain.Mesa;
import domain.Pedido;
import domain.Reserva;

public class GestorBD {

	private static final String URL = "jdbc:sqlite:resources/db/mesaya.db";

	public void crearBD() throws SQLException {
		try {
			Files.createDirectories(Paths.get("resources/db"));
		} catch (IOException e) {
			throw new SQLException("No se pudo crear la carpeta de la base de datos", e);
		}

		String sqlCliente = "CREATE TABLE IF NOT EXISTS cliente ("
				+ "telefono TEXT PRIMARY KEY, nombre TEXT NOT NULL)";
		String sqlMesa = "CREATE TABLE IF NOT EXISTS mesa ("
				+ "numero INTEGER PRIMARY KEY, capacidad INTEGER NOT NULL CHECK(capacidad > 0), "
				+ "x INTEGER NOT NULL, y INTEGER NOT NULL)";
		String sqlReserva = "CREATE TABLE IF NOT EXISTS reserva ("
				+ "id INTEGER PRIMARY KEY AUTOINCREMENT, cliente_telefono TEXT NOT NULL, "
				+ "mesa_numero INTEGER NOT NULL, fecha TEXT NOT NULL, hora TEXT NOT NULL, "
				+ "personas INTEGER NOT NULL CHECK(personas > 0), "
				+ "estado TEXT NOT NULL CHECK(estado IN ('PENDIENTE','SENTADA','NO_PRESENTADA')), "
				+ "UNIQUE(mesa_numero, fecha, hora), "
				+ "FOREIGN KEY(cliente_telefono) REFERENCES cliente(telefono) ON UPDATE CASCADE, "
				+ "FOREIGN KEY(mesa_numero) REFERENCES mesa(numero))";
		String sqlPedido = "CREATE TABLE IF NOT EXISTS pedido ("
				+ "id INTEGER PRIMARY KEY AUTOINCREMENT, mesa_numero INTEGER NOT NULL, "
				+ "platos TEXT NOT NULL, estado TEXT NOT NULL "
				+ "CHECK(estado IN ('EN COLA','PREPARANDO','LISTO')), "
				+ "FOREIGN KEY(mesa_numero) REFERENCES mesa(numero))";

		try (Connection conn = conectar(); Statement stmt = conn.createStatement()) {
			stmt.executeUpdate(sqlCliente);
			stmt.executeUpdate(sqlMesa);
			stmt.executeUpdate(sqlReserva);
			stmt.executeUpdate(sqlPedido);
		}
	}

	private Connection conectar() throws SQLException {
		Connection conn = DriverManager.getConnection(URL);
		try (Statement stmt = conn.createStatement()) {
			stmt.executeUpdate("PRAGMA foreign_keys = ON");
		}
		return conn;
	}

	public void insertarMesa(Mesa mesa) throws SQLException {
		String sql = "INSERT INTO mesa(numero, capacidad, x, y) VALUES(?, ?, ?, ?)";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
			pstmt.setInt(1, mesa.getNumero());
			pstmt.setInt(2, mesa.getCapacidad());
			pstmt.setInt(3, mesa.getX());
			pstmt.setInt(4, mesa.getY());
			pstmt.executeUpdate();
		}
	}

	public List<Mesa> cargarMesas() throws SQLException {
		List<Mesa> resultado = new ArrayList<>();
		String sql = "SELECT numero, capacidad, x, y FROM mesa ORDER BY numero";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql);
				ResultSet rs = pstmt.executeQuery()) {
			while (rs.next()) {
				resultado.add(new Mesa(rs.getInt("numero"), rs.getInt("capacidad"), rs.getInt("x"), rs.getInt("y")));
			}
		}
		return resultado;
	}

	public void insertarCliente(Cliente cliente) throws SQLException {
		String sql = "INSERT INTO cliente(telefono, nombre) VALUES(?, ?)";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
			pstmt.setString(1, cliente.getTelefono());
			pstmt.setString(2, cliente.getNombre());
			pstmt.executeUpdate();
		}
	}

	public List<Cliente> cargarClientes() throws SQLException {
		List<Cliente> resultado = new ArrayList<>();
		String sql = "SELECT nombre, telefono FROM cliente ORDER BY nombre";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql);
				ResultSet rs = pstmt.executeQuery()) {
			while (rs.next()) {
				resultado.add(new Cliente(rs.getString("nombre"), rs.getString("telefono")));
			}
		}
		return resultado;
	}

	public List<Cliente> buscarClientes(String texto) throws SQLException {
		List<Cliente> resultado = new ArrayList<>();
		String sql = "SELECT nombre, telefono FROM cliente "
				+ "WHERE lower(nombre) LIKE ? OR telefono LIKE ? ORDER BY nombre";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
			String filtro = "%" + texto.toLowerCase() + "%";
			pstmt.setString(1, filtro);
			pstmt.setString(2, filtro);
			try (ResultSet rs = pstmt.executeQuery()) {
				while (rs.next()) {
					resultado.add(new Cliente(rs.getString("nombre"), rs.getString("telefono")));
				}
			}
		}
		return resultado;
	}

	public boolean actualizarCliente(String telefonoAnterior, Cliente cliente) throws SQLException {
		String sql = "UPDATE cliente SET telefono = ?, nombre = ? WHERE telefono = ?";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
			pstmt.setString(1, cliente.getTelefono());
			pstmt.setString(2, cliente.getNombre());
			pstmt.setString(3, telefonoAnterior);
			return pstmt.executeUpdate() == 1;
		}
	}

	public boolean borrarCliente(String telefono) throws SQLException {
		String sql = "DELETE FROM cliente WHERE telefono = ?";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
			pstmt.setString(1, telefono);
			return pstmt.executeUpdate() == 1;
		}
	}

	public List<Reserva> cargarReservas() throws SQLException {
		List<Reserva> resultado = new ArrayList<>();
		Map<String, Cliente> clientes = new HashMap<>();
		for (Cliente cliente : cargarClientes()) {
			clientes.put(cliente.getTelefono(), cliente);
		}
		Map<Integer, Mesa> mesas = new HashMap<>();
		for (Mesa mesa : cargarMesas()) {
			mesas.put(mesa.getNumero(), mesa);
		}

		String sql = "SELECT cliente_telefono, mesa_numero, fecha, hora, personas, estado "
				+ "FROM reserva ORDER BY fecha, hora";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql);
				ResultSet rs = pstmt.executeQuery()) {
			while (rs.next()) {
				Cliente cliente = clientes.get(rs.getString("cliente_telefono"));
				Mesa mesa = mesas.get(rs.getInt("mesa_numero"));
				Reserva reserva = new Reserva(cliente, LocalDate.parse(rs.getString("fecha")),
						rs.getString("hora"), rs.getInt("personas"), mesa);
				reserva.setEstado(EstadoReserva.valueOf(rs.getString("estado")));
				resultado.add(reserva);
			}
		}
		return resultado;
	}

	public void insertarReserva(Reserva reserva) throws SQLException {
		String consultaCliente = "SELECT telefono FROM cliente WHERE telefono = ?";
		String insertarCliente = "INSERT INTO cliente(telefono, nombre) VALUES(?, ?)";
		String insertarReserva = "INSERT INTO reserva(cliente_telefono, mesa_numero, fecha, hora, personas, estado) "
				+ "VALUES(?, ?, ?, ?, ?, ?)";
		try (Connection conn = conectar()) {
			conn.setAutoCommit(false);
			try {
				boolean existe;
				try (PreparedStatement pstmt = conn.prepareStatement(consultaCliente)) {
					pstmt.setString(1, reserva.getCliente().getTelefono());
					try (ResultSet rs = pstmt.executeQuery()) {
						existe = rs.next();
					}
				}
				if (!existe) {
					try (PreparedStatement pstmt = conn.prepareStatement(insertarCliente)) {
						pstmt.setString(1, reserva.getCliente().getTelefono());
						pstmt.setString(2, reserva.getCliente().getNombre());
						pstmt.executeUpdate();
					}
				}
				try (PreparedStatement pstmt = conn.prepareStatement(insertarReserva)) {
					pstmt.setString(1, reserva.getCliente().getTelefono());
					pstmt.setInt(2, reserva.getMesa().getNumero());
					pstmt.setString(3, reserva.getFecha().toString());
					pstmt.setString(4, reserva.getHora());
					pstmt.setInt(5, reserva.getPersonas());
					pstmt.setString(6, reserva.getEstado().name());
					pstmt.executeUpdate();
				}
				conn.commit();
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	public boolean actualizarReserva(Reserva reserva) throws SQLException {
		String sql = "UPDATE reserva SET estado = ? WHERE mesa_numero = ? AND fecha = ? AND hora = ?";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
			pstmt.setString(1, reserva.getEstado().name());
			pstmt.setInt(2, reserva.getMesa().getNumero());
			pstmt.setString(3, reserva.getFecha().toString());
			pstmt.setString(4, reserva.getHora());
			return pstmt.executeUpdate() == 1;
		}
	}

	public boolean borrarReserva(Reserva reserva) throws SQLException {
		String sql = "DELETE FROM reserva WHERE mesa_numero = ? AND fecha = ? AND hora = ?";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
			pstmt.setInt(1, reserva.getMesa().getNumero());
			pstmt.setString(2, reserva.getFecha().toString());
			pstmt.setString(3, reserva.getHora());
			return pstmt.executeUpdate() == 1;
		}
	}

	public List<Pedido> cargarPedidos() throws SQLException {
		List<Pedido> resultado = new ArrayList<>();
		Map<Integer, Mesa> mesas = new HashMap<>();
		for (Mesa mesa : cargarMesas()) {
			mesas.put(mesa.getNumero(), mesa);
		}
		String sql = "SELECT id, mesa_numero, platos, estado FROM pedido ORDER BY id";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql);
				ResultSet rs = pstmt.executeQuery()) {
			while (rs.next()) {
				Mesa mesa = mesas.get(rs.getInt("mesa_numero"));
				resultado.add(new Pedido(rs.getInt("id"), mesa, rs.getString("platos"), rs.getString("estado")));
			}
		}
		return resultado;
	}

	public void insertarPedido(Pedido pedido) throws SQLException {
		String sql = "INSERT INTO pedido(mesa_numero, platos, estado) VALUES(?, ?, ?)";
		try (Connection conn = conectar();
				PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			pstmt.setInt(1, pedido.getMesa().getNumero());
			pstmt.setString(2, pedido.getPlatos());
			pstmt.setString(3, pedido.getEstado());
			pstmt.executeUpdate();
			try (ResultSet rs = pstmt.getGeneratedKeys()) {
				if (rs.next()) {
					pedido.setId(rs.getInt(1));
				}
			}
		}
	}

	public boolean actualizarPedido(Pedido pedido) throws SQLException {
		String sql = "UPDATE pedido SET estado = ? WHERE id = ?";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
			pstmt.setString(1, pedido.getEstado());
			pstmt.setInt(2, pedido.getId());
			return pstmt.executeUpdate() == 1;
		}
	}

	public boolean borrarPedido(Pedido pedido) throws SQLException {
		String sql = "DELETE FROM pedido WHERE id = ?";
		try (Connection conn = conectar(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
			pstmt.setInt(1, pedido.getId());
			return pstmt.executeUpdate() == 1;
		}
	}
}

//IAG (herramientas: Claude y ChatGPT): nos ayudaron a planificar y estructurar los ficheros y a decidir qué métodos usar en cada parte.
//SIN-CAMBIOS
