/* Wilcy Victoria Lora
 * Developed the DatabaseManager class and implemented 
 * All database operations (add, update, delete, retrieve).
 * Also assisted with database connectivity and SQL integration.
 */

 /*--- Angelo Fernandez ---
 * Created the Author and Book classes with methods to work with the UI (setters, getters, properties)
 * 
 */

 /* Teresa Perez Hernandez
 * Contribution: LibraryBookManager class,
 * UI Creation(TableView,Input Fields,Buttons),
 * Error Handling
 */

package com.library.project;

import java.sql.*;
import java.util.*;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleIntegerProperty;

import javafx.application.Application;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;


public class LibraryBkManager extends Application {
    //Global Variables
    DatabaseManager dbManager = new DatabaseManager();
    TableView<Book> tableView = new TableView<>();

    public static void main( String[] args ) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        //-----TableView-----//

        //Columns
        TableColumn<Book, String> titleCol = new TableColumn<>("Title");
        titleCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTitle()));
        titleCol.setPrefWidth(200);

        TableColumn<Book, String> authorCol = new TableColumn<>("Author");
        authorCol.setCellValueFactory(data -> data.getValue().authorNameProperty());
        authorCol.setPrefWidth(110);

        TableColumn<Book, Integer> yearCol = new TableColumn<>("Year");
        yearCol.setCellValueFactory(data -> data.getValue().yearPublishedProperty().asObject());
        yearCol.setPrefWidth(90);

        //Display Column Names
        tableView.getColumns().addAll(titleCol, authorCol, yearCol);
        
        //Load Data to Table View
        List<Book> books = dbManager.getAllBooks();
        tableView.setItems(FXCollections.observableArrayList(books));


        //--Input Fields--//
        TextField titleField = new TextField();
        titleField.setPromptText("Enter Book Title");
        
        TextField yearField = new TextField();
        yearField.setPromptText("Enter Year Published");

        ComboBox<Author> authorComboBox = new ComboBox<>();
        authorComboBox.setPromptText("Select Author");
        //Load Auhthor Selection ComboBox with Data
        ObservableList<Author> authorList = fetchAuthors();
        authorComboBox.setItems(authorList);

        
        //---Buttons---//
        Button addBtn = new Button("Add");
        addBtn.setOnAction( e -> {
            //Get User Input
            String title = titleField.getText().trim();
            Author selectedAuthor = authorComboBox.getValue();
            String yearText = yearField.getText().trim();

            //User Input Handling: Pop up message to write in all input fields
            if (title.isEmpty() || selectedAuthor == null || yearText.isEmpty()) {
                showAlert("Missing information", 
                "Please write in all fields.");
                return;
            }

            try {
                int yearPublished = Integer.parseInt(yearText);
                
                Book newBook = new Book (0, title, selectedAuthor.getName(), yearPublished);

                //Year Published Input Validation
                if (yearPublished < 1901 || yearPublished > 2155) {
                    showAlert("Invalide Year", 
                    "Year must be between 1901 and 2155.");
                    return;
                }

                //Invoke addANewBook method to add book to records, passing Book and Author
                dbManager.addANewBook(newBook, selectedAuthor);
                refreshTableView();
                
                //Clear input fields after adding record
                titleField.clear();
                yearField.clear();
            } catch (NumberFormatException ex) {
                showAlert("Invalide Year", 
                "Year must be between 1901 and 2155.");
                return;
            }
        });
        
        Button updateBtn = new Button("Update");
        updateBtn.setOnAction(e -> {
            // Select book to update
            Book selectedBook = tableView.getSelectionModel().getSelectedItem();

            //User Input Handling if not selected record
            if (selectedBook == null) {
                showAlert("No Selection", "Please select a book to update");
                return;
            }

            // Get User Input
            String updatedTitle = titleField.getText().trim();
            Author updatedAuthor = authorComboBox.getValue();
            String updatedYear = yearField.getText().trim();

            //Year Published Input Validation
            try {
                int updateYear = Integer.parseInt(updatedYear);

                if (updateYear < 1901 || updateYear > 2155) {
                    showAlert("Invalid Year", "Year must be between 1901 and 2155.");
                    return;
                }

                //If any of Title, Auhtor or Year Publsihed selections are empty, display message to fill fields
                if (updatedTitle.isEmpty() || updatedAuthor == null || updatedYear.isEmpty()) {
                showAlert("Missing Information", "Please fill in all fields.");
                return;
                }

            //Create new Book object with existing ID and updated values
            Book updatedBook = new Book(
                selectedBook.getbookID(),
                updatedTitle,
                updatedAuthor.getName(),
                updateYear
            );

            //Update the existing record by invoking the update method
            dbManager.updateAnExistingBook(updatedBook, updatedAuthor);
            refreshTableView();

            //Clears fields out
            titleField.clear();
            authorComboBox.setValue(null);
            yearField.clear();
            } catch (NumberFormatException ex) {
                showAlert("Invalid year", "Year must be between 1901 and 2155.");
            }
        });

        Button deleteBtn = new Button("Delete");
        deleteBtn.setOnAction( e -> {
            //Select record to delete
            Book selectedBook = (Book) tableView.getSelectionModel().getSelectedItem();

            //If record is not selected
            if (selectedBook == null) {
                showAlert("No Selection", "Please select a book to delete");
                 return;
            }

            //Delete Confrimation Popup
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Deletion");
            confirm.setHeaderText(null);
            confirm.setContentText("Are you sure you want to delete?");

            //If confirm, delete record by invoking deleteABook method
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                dbManager.deleteABook(selectedBook.getbookID());
                refreshTableView();
            }
        });

        Button refreshBtn = new Button("Refresh");
        refreshBtn.setOnAction( e -> {
            refreshTableView();
            
            //List to hold Authors
            List<Author> authors = new ArrayList<>();

            //Execute statment to fetch Authros from Authors table
            String query = "SELECT AuthorID, Name FROM Authors";

            //Database connection to execute query
            try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/librarydb", "scott", "tiger");
                Statement stmt = conn.createStatement();
                ResultSet rs   = stmt.executeQuery(query)) {

                    //Loop through the rows Title, (Author)Name, YearPublished and BookID
                    while (rs.next()) {
                        authors.add(new Author(rs.getInt("AuthorID"), rs.getString("Name")));
                    }

                    //Create a book object from data and add to Combo Box
                    authorComboBox.getItems().clear();
                    authorComboBox.getItems().addAll(authors);
                } catch (SQLException ex) {
                    System.out.println("Error retrieving authors: " + ex.getMessage());
                }

        });
        //---End of Buttons---//

        //------ Layout ------//
        //Right-side control panel
        tableView.setPrefWidth(400);

        VBox controls = new VBox(10);
        controls.setPadding(new Insets(5));
        controls.setAlignment(Pos.TOP_LEFT); //aligns controls to top-left of VBox

        //Space to move down buttons
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        //Add all controls to VBox
        controls.getChildren().addAll(
            titleField,
            yearField,
            authorComboBox,
            spacer,
            addBtn,
            updateBtn,
            deleteBtn,
            refreshBtn
            );

        //Wrap everything in HBox: TableView on left, controls on right
        HBox rootLayout = new HBox(10);
        rootLayout.setPadding(new Insets(10));
        rootLayout.getChildren().addAll(tableView, controls);
        
        //Scene Set Up
        Scene scene = new Scene(rootLayout, 650, 400);
        primaryStage.setTitle("Library Manager");
        primaryStage.setScene(scene);
        primaryStage.show();

        //Exit Confirmation Pop Up
        primaryStage.setOnCloseRequest(event -> {
            Alert exitAlert = new Alert(Alert.AlertType.CONFIRMATION);
            exitAlert.setTitle("Exit Confirmation");
            exitAlert.setHeaderText(null);
            exitAlert.setContentText("Are you sure you "
            + "want to exit the application?");

            Optional<ButtonType> result =exitAlert.showAndWait();
            if (result.isPresent() && result.get() != ButtonType.OK) {
                event.consume(); //Cancel close request
            }
        });
    }

    //Fetch Authors from Author Class
    public ObservableList<Author> fetchAuthors() {
        ObservableList<Author> authors = FXCollections.observableArrayList();

        String query = "SELECT AuthorID, Name FROM authors";

        try (Connection conn = DriverManager.getConnection
        ("jdbc:mysql://localhost:3306/librarydb", "scott", "tiger");
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                int id = rs.getInt("AuthorID");
                String name = rs.getString("Name");
                authors.add(new Author(id, name));
            }
        } catch (SQLException e) {
            System.err.println("Failed to load authors: " + e.getMessage());
        }
        return authors;
    }

    //Reload Data for the Table View
    private void refreshTableView() {
        List<Book> latestBooks = dbManager.getAllBooks();
        ObservableList<Book> observableList = FXCollections.observableArrayList(latestBooks);
        tableView.setItems(observableList);
    }

    //Pop-Up Message Template
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}


class DatabaseManager {
    //Connection setup
    private Connection conn;

    public DatabaseManager() {
        //Try Database connection; if not able to connect, display error message
        try {
            conn = DriverManager.getConnection
            ("jdbc:mysql://localhost:3306/librarydb", "scott", "tiger");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    //---Methods---//

    //--getAllBooks Method---//
    public List<Book> getAllBooks() {
    List<Book> books = new ArrayList<>();

    String query = "SELECT b.BookID, b.Title, b.YearPublished, a.Name " +
                   "FROM Books b JOIN authors a ON b.AuthorID = a.AuthorID";

    try (Connection conn = DriverManager.getConnection(
            "jdbc:mysql://localhost:3306/librarydb", "scott", "tiger");
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                int id = rs.getInt("BookID");
                String title = rs.getString("Title");
                String authorName = rs.getString("Name");
                int year = rs.getInt("YearPublished");
                books.add(new Book(id, title, authorName, year));
            }

    } catch (SQLException e) {
        e.printStackTrace();
    }

    return books;
}

    //--addANewBook Method---//
    public void addANewBook(Book book, Author selectedAuthor) {
        String query = "INSERT INTO Books (Title, AuthorID, YearPublished) VALUES (?, ?, ?)";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/librarydb", "scott", "tiger");
         PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, book.getTitle());
            pstmt.setInt(2, selectedAuthor.getAuthorID()); 
            pstmt.setInt(3, book.getYearPublished());

            int rowsInserted = pstmt.executeUpdate();

    } catch (SQLException e) {
        System.err.println("Error adding book: " + e.getMessage());
    }
}

    //--updateAnExistingBook Method---//
    public void updateAnExistingBook(Book book, Author author) {
    String query = "UPDATE Books SET Title = ?, AuthorID = ?, YearPublished = ? WHERE BookID = ?";

    try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/librarydb", "scott", "tiger");
         PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, book.getTitle());
            pstmt.setLong(2, author.getAuthorID());
            pstmt.setInt(3, book.getYearPublished());
            pstmt.setInt(4, book.getbookID());

        pstmt.executeUpdate();

    } catch (SQLException e) {
        System.err.println("Error updating book: " + e.getMessage());
    }
}

    //--deleteABook Method---// 
    public void deleteABook(int bookID) {
        String query = "DELETE FROM Books WHERE BookID = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, bookID);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    //--refreshTheData Method--//
    // Reload all the books manually using a SQL join
    public List<Book> refreshTheData() {
        return getAllBooks();
    }
} 


class Book {
    // --establishments--
    private final SimpleIntegerProperty bookID;
    private final SimpleStringProperty title;
    private final SimpleStringProperty authorName;
    private final SimpleIntegerProperty yearPublished;

// --constructor--
public Book(int bookID, String title, String authorName, int yearPublished) {

this.bookID = new SimpleIntegerProperty (bookID);
this.title = new SimpleStringProperty (title);
this.authorName = new SimpleStringProperty (authorName);
this.yearPublished = new SimpleIntegerProperty(yearPublished);
}
// --getters--
public int getbookID() {
    return bookID.get(); 
    }

public String getTitle(){
    return title.get();
    }

public String getAuthorName(){
    return authorName.get();
    }

public int getYearPublished(){
    return yearPublished.get();
    }

// --controls-- binds columns to the object properties


public SimpleIntegerProperty bookIDProperty(){
    return bookID;
    }

public SimpleStringProperty titleProperty(){
    return title;
    }

public SimpleStringProperty authorNameProperty(){
    return authorName;
    }

public SimpleIntegerProperty yearPublishedProperty(){
    return yearPublished;
    }
// setters

public void setBookID(int bookID) { 
    
    this.bookID.set(bookID); 
    }

public void setTitle(String title){

    this.title.set(title);
    }

public void setAuthorName(String authorName){
    this.authorName.set(authorName);
    }

public void setYearPublished(int year){
    this.yearPublished.set(year);
    }
    
}


class Author {
    
    private final SimpleIntegerProperty authorID;
    private final SimpleStringProperty name;

    // --Constructor--
    public Author(int authorID, String name){

this.authorID = new SimpleIntegerProperty(authorID);
this.name = new SimpleStringProperty(name);

    }
    // --getter--
public int getAuthorID(){
    return authorID.get();
}
public String getName (){
    return name.get();
}

// ---setters---
public void setAuthorID(int authorID){
    this.authorID.set(authorID);
}

public void setName(String name){
    this.name.set(name);
}

public SimpleIntegerProperty authorIDProperty(){
    return authorID;
}
public SimpleStringProperty nameProperty(){
    return name;
}


// display for the combobox :)
@Override
public String toString(){
    return name.get();
}
}