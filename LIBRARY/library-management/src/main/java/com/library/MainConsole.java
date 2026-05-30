package com.library;

import com.google.firebase.database.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;

public class MainConsole {

    static DatabaseReference booksRef;
    static DatabaseReference borrowRef;

    public static void main(String[] args) {
        FirebaseConfig.initializeFirebase();
        booksRef = FirebaseDatabase.getInstance().getReference("books");
        borrowRef = FirebaseDatabase.getInstance().getReference("borrowRecords");

        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("\n===== LIBRARY MENU =====");
            System.out.println("1. Add Book");
            System.out.println("2. View Books");
            System.out.println("3. Issue Book");
            System.out.println("4. Return Book");
            System.out.println("5. View Borrowed Books");
            System.out.println("6. Delete Book");
            System.out.println("7. Exit");

            int choice = sc.nextInt();
            sc.nextLine(); // consume newline

            switch (choice) {
                case 1:
                    addBook(sc);
                    break;
                case 2:
                    viewBooks();
                    break;
                case 3:
                    issueBook(sc);
                    break;
                case 4:
                    returnBook(sc);
                    break;
                case 5:
                    viewBorrowedBooks();
                    break;
                case 6:
                    deleteBook(sc);
                    break;
                case 7:
                    System.out.println("Exiting... 👋");
                    return;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }

    // --- ADD BOOK ---
    public static void addBook(Scanner sc) {
        System.out.print("Enter Book ID: ");
        String id = sc.nextLine();
        System.out.print("Enter Title: ");
        String title = sc.nextLine();
        System.out.print("Enter Author: ");
        String author = sc.nextLine();
        System.out.print("Enter Total Copies: ");
        int copies = sc.nextInt();
        sc.nextLine();

        Book book = new Book(id, title, author, copies);
        try {
            booksRef.child(id).setValueAsync(book).get();
            System.out.println("Book Added Successfully 📚✅");
        } catch (Exception e) {
            System.out.println("Error adding book ❌");
            e.printStackTrace();
        }
    }

    // --- VIEW BOOKS ---
    public static void viewBooks() {
        System.out.println("Fetching books...");
        booksRef.addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(DataSnapshot snapshot) {
                System.out.println("\n--- Book List ---");
                if (!snapshot.hasChildren()) {
                    System.out.println("No books found ❌");
                    return;
                }
                for (DataSnapshot data : snapshot.getChildren()) {
                    Book book = data.getValue(Book.class);
                    System.out.println(book.id + " | " + book.title + " | " + book.author +
                            " | Total: " + book.totalCopies + " | Available: " + book.availableCopies);
                }
            }

            public void onCancelled(DatabaseError error) {
                System.out.println("Error: " + error.getMessage());
            }
        });
    }

    // --- ISSUE BOOK ---
    public static void issueBook(Scanner sc) {
        System.out.print("Enter Book ID: ");
        String bookId = sc.nextLine();
        System.out.print("Enter Student Name: ");
        String student = sc.nextLine();

        booksRef.child(bookId).addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    System.out.println("Book not found ❌");
                    return;
                }
                Book book = snapshot.getValue(Book.class);
                if (book.availableCopies <= 0) {
                    System.out.println("No copies available ❌");
                    return;
                }

                // Update available copies
                book.availableCopies--;
                booksRef.child(bookId).setValueAsync(book);

                // Create borrow record
                String recordId = borrowRef.push().getKey();
                BorrowRecord record = new BorrowRecord(bookId, student, LocalDate.now().toString(), null);
                borrowRef.child(recordId).setValueAsync(record);

                System.out.println("Book issued successfully ✅");
            }

            public void onCancelled(DatabaseError error) {
            }
        });
    }

    // --- RETURN BOOK ---
    public static void returnBook(Scanner sc) {
        System.out.print("Enter Book ID: ");
        String bookId = sc.nextLine();
        System.out.print("Enter Student Name: ");
        String student = sc.nextLine();

        borrowRef.addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(DataSnapshot snapshot) {
                boolean found = false;
                for (DataSnapshot data : snapshot.getChildren()) {
                    BorrowRecord record = data.getValue(BorrowRecord.class);
                    if (record.bookId.equals(bookId) && record.studentName.equals(student)
                            && record.returnDate == null) {
                        found = true;
                        record.returnDate = LocalDate.now().toString();
                        data.getRef().setValueAsync(record);

                        // Update available copies
                        booksRef.child(bookId).addListenerForSingleValueEvent(new ValueEventListener() {
                            public void onDataChange(DataSnapshot snap) {
                                Book book = snap.getValue(Book.class);
                                book.availableCopies++;
                                booksRef.child(bookId).setValueAsync(book);
                                // Calculate fine
                                long days = ChronoUnit.DAYS.between(LocalDate.parse(record.borrowDate),
                                        LocalDate.parse(record.returnDate));
                                long fine = days > 14 ? (days - 14) * 5 : 0; // ₹5 per day after 14 days
                                System.out.println("Book returned successfully ✅ Fine: ₹" + fine);
                            }

                            public void onCancelled(DatabaseError error) {
                            }
                        });
                        break;
                    }
                }
                if (!found)
                    System.out.println("No matching borrow record found ❌");
            }

            public void onCancelled(DatabaseError error) {
            }
        });
    }

    // --- VIEW BORROWED BOOKS ---
    public static void viewBorrowedBooks() {
        borrowRef.addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(DataSnapshot snapshot) {
                System.out.println("\n--- Borrowed Books ---");
                if (!snapshot.hasChildren()) {
                    System.out.println("No records ❌");
                    return;
                }

                for (DataSnapshot data : snapshot.getChildren()) {
                    BorrowRecord record = data.getValue(BorrowRecord.class);
                    String status = (record.returnDate == null) ? "Not returned" : "Returned";
                    System.out.println(record.studentName + " | Book ID: " + record.bookId +
                            " | Borrowed: " + record.borrowDate + " | Return: " + record.returnDate + " | Status: "
                            + status);
                }
            }

            public void onCancelled(DatabaseError error) {
            }
        });
    }

    // --- DELETE BOOK ---
    public static void deleteBook(Scanner sc) {
        System.out.print("Enter Book ID to delete: ");
        String id = sc.nextLine();
        try {
            booksRef.child(id).removeValueAsync().get();
            System.out.println("Book Deleted Successfully ❌");
        } catch (Exception e) {
            System.out.println("Error deleting book ❌");
            e.printStackTrace();
        }
    }
}