package db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import domain.Cliente;
import domain.Mesa;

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
}

//IAG (herramientas: Claude y ChatGPT): nos ayudaron a planificar y estructurar los ficheros y a decidir qué métodos usar en cada parte.
//SIN-CAMBIOS
