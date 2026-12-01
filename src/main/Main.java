package main;

import java.sql.SQLException;

import javax.swing.JOptionPane;

import domain.Restaurante;
import gui.VentanaPrincipal;

public class Main {

	public static void main(String[] args) {
		try {
			Restaurante restaurante = new Restaurante();
			VentanaPrincipal ventana = new VentanaPrincipal(restaurante);
			ventana.setVisible(true);
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(null, e.getMessage(), "Error de base de datos", JOptionPane.ERROR_MESSAGE);
		}
	}
}

//IAG (herramientas: Claude y ChatGPT): nos ayudaron a planificar y estructurar los ficheros y a decidir qué métodos usar en cada parte.
//SIN-CAMBIOS
