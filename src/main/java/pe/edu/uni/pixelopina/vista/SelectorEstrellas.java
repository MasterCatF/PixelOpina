package pe.edu.uni.pixelopina.vista;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/** Control para elegir de 1 a 5 estrellas con el mouse (vista previa al pasar el cursor). */
public class SelectorEstrellas extends HBox {

    private final IntegerProperty valor = new SimpleIntegerProperty(0);
    private final Label[] estrellas = new Label[5];

    public SelectorEstrellas() {
        super(4);
        getStyleClass().add("selector-estrellas");
        for (int i = 0; i < 5; i++) {
            final int n = i + 1;
            Label l = new Label("★");
            l.getStyleClass().add("estrella-sel");
            l.setOnMouseEntered(e -> pintar(n));
            l.setOnMouseExited(e -> pintar(valor.get()));
            l.setOnMouseClicked(e -> valor.set(n));
            estrellas[i] = l;
            getChildren().add(l);
        }
        valor.addListener((o, a, n) -> pintar(n.intValue()));
        pintar(0);
    }

    private void pintar(int n) {
        for (int i = 0; i < 5; i++) {
            estrellas[i].getStyleClass().remove("encendida");
            if (i < n) estrellas[i].getStyleClass().add("encendida");
        }
    }

    public IntegerProperty valorProperty() { return valor; }

    public int getValor() { return valor.get(); }

    public void setValor(int v) { valor.set(v); }
}
