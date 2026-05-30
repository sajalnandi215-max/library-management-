package com.library;

public class BorrowRecord {
    public String bookId;
    public String studentName;
    public String borrowDate; // YYYY-MM-DD
    public String returnDate; // null if not returned

    public BorrowRecord() {
    }

    public BorrowRecord(String bookId, String studentName, String borrowDate, String returnDate) {
        this.bookId = bookId;
        this.studentName = studentName;
        this.borrowDate = borrowDate;
        this.returnDate = returnDate;
    }
}