package com.library;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;

import java.io.FileInputStream;

public class FirebaseConfig {

    public static void initializeFirebase() {
        try {
            FileInputStream serviceAccount = new FileInputStream(
                    "D:\\LIBRARY\\library-management\\librarymanagementsystem-firebase-adminsdk.json");

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .setDatabaseUrl("https://librarymanagementsystem-89285-default-rtdb.firebaseio.com/")
                    .build();

            FirebaseApp.initializeApp(options);
            System.out.println("Firebase Connected Successfully 🚀");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}