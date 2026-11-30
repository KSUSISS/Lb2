module ru.kafpin.frostbuy {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires java.sql;
    requires org.slf4j;
    requires com.h2database;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;


    opens ru.kafpin.frostbuy to javafx.fxml;
    exports ru.kafpin.frostbuy;
}
