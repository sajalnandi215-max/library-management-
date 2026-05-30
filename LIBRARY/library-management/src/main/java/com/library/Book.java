package com.library;

public class Book {
    public String id;
    public String title;
    public String author;
    public int totalCopies;
    public int availableCopies;

    public Book() {
    } // Firebase needs default constructor

    public Book(String id, String title, String author, int totalCopies) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
    }
}