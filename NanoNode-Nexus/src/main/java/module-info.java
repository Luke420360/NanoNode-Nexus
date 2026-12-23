open module com.example.nanonodenexus {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;

    requires com.almasb.fxgl.all;
    requires java.sql;

    //opens com.example.nanonodenexus to javafx.fxml;
    exports com.example.nanonodenexus;
}
