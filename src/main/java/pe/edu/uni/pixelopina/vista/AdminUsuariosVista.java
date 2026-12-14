package pe.edu.uni.pixelopina.vista;

import javafx.collections.FXCollections;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pe.edu.uni.pixelopina.modelo.Rol;
import pe.edu.uni.pixelopina.modelo.Usuario;
import pe.edu.uni.pixelopina.servicio.AdminServicio;
import pe.edu.uni.pixelopina.servicio.Servicios;

import java.time.format.DateTimeFormatter;
import java.util.List;

import static pe.edu.uni.pixelopina.vista.MisResenasVista.col;

/** Gestión de usuarios: roles y suspensión de cuentas. */
public class AdminUsuariosVista extends VBox {

    private final TableView<Usuario> tabla = new TableView<>();
    private final AdminServicio servicio = Servicios.get().admin();

    public AdminUsuariosVista() {
        super(16);
        getStyleClass().add("vista");
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        tabla.getColumns().add(col("ID", 50, u -> String.valueOf(u.id())));
        tabla.getColumns().add(col("Usuario", 150, Usuario::nombreUsuario));
        tabla.getColumns().add(col("Correo", 220, Usuario::correo));
        tabla.getColumns().add(col("Rol", 100, u -> u.rol().name()));
        tabla.getColumns().add(col("Edad", 100, u -> u.rangoEdad() == null ? "—" : u.rangoEdad().getEtiqueta()));
        tabla.getColumns().add(col("Estado", 100, u -> u.activo() ? "Activo" : "Suspendido"));
        tabla.getColumns().add(col("Registro", 100, u -> u.fechaRegistro() == null ? "" : u.fechaRegistro().format(f)));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(tabla, Priority.ALWAYS);

        Button rol = new Button("Cambiar rol (USUARIO ⇄ ADMIN)");
        rol.setOnAction(e -> {
            Usuario u = tabla.getSelectionModel().getSelectedItem();
            Componentes.intentar(() -> {
                servicio.cambiarRol(u, u.rol() == Rol.ADMIN ? Rol.USUARIO : Rol.ADMIN);
                Componentes.toast("Rol actualizado");
                cargar();
            });
        });
        Button estado = new Button("Suspender / reactivar");
        estado.getStyleClass().add("danger");
        estado.setOnAction(e -> {
            Usuario u = tabla.getSelectionModel().getSelectedItem();
            Componentes.intentar(() -> {
                servicio.cambiarEstado(u, !u.activo());
                Componentes.toast(u.activo() ? "Cuenta suspendida" : "Cuenta reactivada");
                cargar();
            });
        });
        for (Button b : List.of(rol, estado)) {
            b.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());
        }
        getChildren().addAll(Componentes.encabezado("Usuarios", "Administra roles y suspende cuentas que incumplan las normas"),
                new HBox(10, rol, estado), tabla);
        cargar();
    }

    private void cargar() {
        tabla.setItems(FXCollections.observableArrayList(servicio.usuarios()));
    }
}
