package com.library;

import com.google.firebase.database.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class LibraryController {

    private DatabaseReference booksRef;
    private DatabaseReference borrowRef;

    private TableView<Book> booksTable;
    private TableView<BorrowRecord> borrowTable;

    private ObservableList<Book> booksList = FXCollections.observableArrayList();
    private ObservableList<BorrowRecord> borrowList = FXCollections.observableArrayList();

    private boolean isAdmin; // ✅ NEW

    public LibraryController(boolean isAdmin) {
        this.isAdmin = isAdmin; // ✅ STORE ADMIN VALUE
        booksRef = FirebaseDatabase.getInstance().getReference("books");
        borrowRef = FirebaseDatabase.getInstance().getReference("borrowRecords");
    }

    public BorderPane getMainLayout() {
        BorderPane mainLayout = new BorderPane();

        TabPane tabPane = new TabPane();

        Tab booksTab = new Tab("Books", getBooksTab());
        Tab borrowTab = new Tab("Borrow / Return", getBorrowTab());
        Tab borrowedTab = new Tab("Borrowed Books", getBorrowedTab());

        tabPane.getTabs().addAll(booksTab, borrowTab, borrowedTab);
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        mainLayout.setCenter(tabPane);
        return mainLayout;
    }

    // ------------------ BOOKS TAB ------------------
    private VBox getBooksTab() {
        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(10));

        booksTable = new TableView<>();

        TextField searchField = new TextField();
        searchField.setPromptText("Search by ID / Title / Author...");

        TableColumn<Book, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().id));

        TableColumn<Book, String> titleCol = new TableColumn<>("Title");
        titleCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().title));

        TableColumn<Book, String> authorCol = new TableColumn<>("Author");
        authorCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().author));

        TableColumn<Book, String> totalCol = new TableColumn<>("Total");
        totalCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                String.valueOf(c.getValue().totalCopies)));

        TableColumn<Book, String> availCol = new TableColumn<>("Available");
        availCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                String.valueOf(c.getValue().availableCopies)));

        booksTable.getColumns().addAll(idCol, titleCol, authorCol, totalCol, availCol);

        FilteredList<Book> filteredList = new FilteredList<>(booksList, b -> true);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredList.setPredicate(book -> {
                if (newVal == null || newVal.isEmpty())
                    return true;

                String keyword = newVal.toLowerCase();

                return book.id.toLowerCase().contains(keyword)
                        || book.title.toLowerCase().contains(keyword)
                        || book.author.toLowerCase().contains(keyword);
            });
        });

        SortedList<Book> sortedList = new SortedList<>(filteredList);
        sortedList.comparatorProperty().bind(booksTable.comparatorProperty());

        booksTable.setItems(sortedList);

        HBox form = new HBox(10);

        TextField idField = new TextField();
        idField.setPromptText("Book ID");

        TextField titleField = new TextField();
        titleField.setPromptText("Title");

        TextField authorField = new TextField();
        authorField.setPromptText("Author");

        TextField copiesField = new TextField();
        copiesField.setPromptText("Copies");

        Button addBtn = new Button("Add Book");
        Button deleteBtn = new Button("Delete");

        // ✅ ADMIN CONTROL
        if (!isAdmin) {
            addBtn.setDisable(true);
            deleteBtn.setDisable(true);
        }

        addBtn.setOnAction(e -> {
            try {
                String id = idField.getText().trim();
                String title = titleField.getText().trim();
                String author = authorField.getText().trim();
                int copies = Integer.parseInt(copiesField.getText().trim());

                if (id.isEmpty() || title.isEmpty()) {
                    new Alert(Alert.AlertType.WARNING, "Fill all fields").show();
                    return;
                }

                Book book = new Book(id, title, author, copies);
                booksRef.child(id).setValueAsync(book);

                fetchBooks();

                idField.clear();
                titleField.clear();
                authorField.clear();
                copiesField.clear();

            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Invalid input").show();
            }
        });

        deleteBtn.setOnAction(e -> {
            Book selected = booksTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                booksRef.child(selected.id).removeValueAsync();
                fetchBooks();
            }
        });

        form.getChildren().addAll(idField, titleField, authorField, copiesField, addBtn, deleteBtn);

        vbox.getChildren().addAll(
                new Label("Books Library:"),
                searchField,
                booksTable,
                form);

        fetchBooks();
        return vbox;
    }

    // ------------------ REST CODE SAME ------------------

    private void fetchBooks() {
        booksRef.addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(DataSnapshot snapshot) {
                booksList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Book book = data.getValue(Book.class);
                    if (book != null)
                        booksList.add(book);
                }
            }

            public void onCancelled(DatabaseError error) {
            }
        });
    }

    // ------------------ BORROW TAB ------------------
    private VBox getBorrowTab() {
        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(10));

        Label issueLabel = new Label("Issue Book");
        issueLabel.setFont(new Font(16));

        HBox issueBox = new HBox(10);

        TextField studentField = new TextField();
        studentField.setPromptText("Student Name");

        TextField bookIdField = new TextField();
        bookIdField.setPromptText("Book ID");

        Button issueBtn = new Button("Issue");

        // ✅ NOW EVERYONE CAN ISSUE BOOK
        issueBtn.setOnAction(e -> {
            String student = studentField.getText().trim();
            String bookId = bookIdField.getText().trim();

            if (student.isEmpty() || bookId.isEmpty()) {
                new Alert(Alert.AlertType.WARNING, "Fill all fields").show();
                return;
            }

            // 🔥 CONFIRMATION POPUP
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Issue");
            confirm.setHeaderText(null);
            confirm.setContentText("Issue this book to " + student + "?");

            if (confirm.showAndWait().get() != ButtonType.OK) {
                return; // ❌ Cancel
            }

            // Continue your existing Firebase logic...

            booksRef.child(bookId).addListenerForSingleValueEvent(new ValueEventListener() {
                public void onDataChange(DataSnapshot snapshot) {

                    if (!snapshot.exists()) {
                        new Alert(Alert.AlertType.ERROR, "Book not found").show();
                        return;
                    }

                    Book book = snapshot.getValue(Book.class);

                    if (book == null || book.availableCopies <= 0) {
                        new Alert(Alert.AlertType.WARNING, "No copies available").show();
                        return;
                    }

                    book.availableCopies--;
                    booksRef.child(bookId).setValueAsync(book);

                    String recordId = borrowRef.push().getKey();
                    BorrowRecord record = new BorrowRecord(
                            bookId,
                            student,
                            LocalDate.now().toString(),
                            null);

                    borrowRef.child(recordId).setValueAsync(record);

                    fetchBooks();
                    fetchBorrowed();

                    new Alert(Alert.AlertType.INFORMATION, "Book Issued!").show();

                    studentField.clear();
                    bookIdField.clear();
                }

                public void onCancelled(DatabaseError error) {
                    new Alert(Alert.AlertType.ERROR, "Database error").show();
                }
            });
        });

        issueBox.getChildren().addAll(studentField, bookIdField, issueBtn);

        // ---------------- RETURN ----------------
        Label returnLabel = new Label("Return Book");
        returnLabel.setFont(new Font(16));

        HBox returnBox = new HBox(10);

        TextField studentReturn = new TextField();
        studentReturn.setPromptText("Student Name");

        TextField bookReturn = new TextField();
        bookReturn.setPromptText("Book ID");

        Button returnBtn = new Button("Return");

        returnBtn.setOnAction(e -> {
            String student = studentReturn.getText().trim();
            String bookId = bookReturn.getText().trim();

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Return");
            confirm.setHeaderText(null);
            confirm.setContentText("Return this book?");

            if (confirm.showAndWait().get() != ButtonType.OK) {
                return;
            }

            // Continue existing return logic...

            borrowRef.addListenerForSingleValueEvent(new ValueEventListener() {
                public void onDataChange(DataSnapshot snapshot) {
                    for (DataSnapshot data : snapshot.getChildren()) {
                        BorrowRecord record = data.getValue(BorrowRecord.class);

                        if (record != null &&
                                record.bookId.equals(bookId) &&
                                record.studentName.equals(student) &&
                                record.returnDate == null) {

                            record.returnDate = LocalDate.now().toString();
                            data.getRef().setValueAsync(record);

                            booksRef.child(bookId).addListenerForSingleValueEvent(new ValueEventListener() {
                                public void onDataChange(DataSnapshot snap) {
                                    Book book = snap.getValue(Book.class);
                                    if (book != null) {
                                        book.availableCopies++;
                                        booksRef.child(bookId).setValueAsync(book);
                                    }

                                    fetchBooks();
                                    fetchBorrowed();

                                    long days = ChronoUnit.DAYS.between(
                                            LocalDate.parse(record.borrowDate),
                                            LocalDate.parse(record.returnDate));

                                    long fine = days > 14 ? (days - 14) * 5 : 0;

                                    new Alert(Alert.AlertType.INFORMATION,
                                            "Returned! Fine: ₹" + fine).show();
                                }

                                public void onCancelled(DatabaseError error) {
                                }
                            });
                            break;
                        }
                    }
                }

                public void onCancelled(DatabaseError error) {
                }
            });
        });

        returnBox.getChildren().addAll(studentReturn, bookReturn, returnBtn);

        vbox.getChildren().addAll(issueLabel, issueBox, returnLabel, returnBox);

        return vbox;
    }

    // ---------------- BORROWED TABLE ----------------
    private VBox getBorrowedTab() {
        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(10));

        borrowTable = new TableView<>();

        TableColumn<BorrowRecord, String> studentCol = new TableColumn<>("Student");
        studentCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().studentName));

        TableColumn<BorrowRecord, String> bookCol = new TableColumn<>("Book ID");
        bookCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().bookId));

        TableColumn<BorrowRecord, String> borrowCol = new TableColumn<>("Borrow Date");
        borrowCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().borrowDate));

        TableColumn<BorrowRecord, String> returnCol = new TableColumn<>("Return");
        returnCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().returnDate == null ? "-" : c.getValue().returnDate));

        borrowTable.getColumns().addAll(studentCol, bookCol, borrowCol, returnCol);
        borrowTable.setItems(borrowList);

        vbox.getChildren().addAll(new Label("Borrowed Books:"), borrowTable);

        fetchBorrowed();
        return vbox;
    }

    private void fetchBorrowed() {
        borrowRef.addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(DataSnapshot snapshot) {
                borrowList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    BorrowRecord record = data.getValue(BorrowRecord.class);
                    if (record != null)
                        borrowList.add(record);
                }
            }

            public void onCancelled(DatabaseError error) {
            }
        });
    }
}