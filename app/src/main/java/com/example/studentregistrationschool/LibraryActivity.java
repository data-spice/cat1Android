
package com.example.studentregistrationschool;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class LibraryActivity extends AppCompatActivity {

    EditText studentId, isbn, author, bookTitle;
    EditText dateBorrowed, dateReturn;
    Button nextHostel;

    String studentName, registrationNumber;
    String gender, course, department;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_library);

        studentId = findViewById(R.id.studentId);
        isbn = findViewById(R.id.isbn);
        author = findViewById(R.id.author);
        bookTitle = findViewById(R.id.bookTitle);
        dateBorrowed = findViewById(R.id.dateBorrowed);
        dateReturn = findViewById(R.id.dateReturn);
        nextHostel = findViewById(R.id.nextHostel);

        Intent previous = getIntent();

        studentName = previous.getStringExtra("student_name");
        String id = previous.getStringExtra("student_id");
        registrationNumber = previous.getStringExtra("registration_number");
        gender = previous.getStringExtra("gender");
        course = previous.getStringExtra("course");
        department = previous.getStringExtra("department");

        studentId.setText(id);

        dateBorrowed.setOnClickListener(v ->
                showDatePicker(dateBorrowed));

        dateReturn.setOnClickListener(v ->
                showDatePicker(dateReturn));

        nextHostel.setOnClickListener(v -> continueToHostel());
    }

    private void showDatePicker(EditText field) {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, day) -> {
                    String date = String.format(
                            java.util.Locale.getDefault(),
                            "%04d-%02d-%02d",
                            year, month + 1, day);

                    field.setText(date);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        dialog.show();
    }

    private void continueToHostel() {

        String bookIsbn = isbn.getText().toString().trim();
        String bookAuthor = author.getText().toString().trim();
        String title = bookTitle.getText().toString().trim();

        String borrowed = dateBorrowed.getText().toString().trim();
        String returned = dateReturn.getText().toString().trim();
        String enteredStudentId = studentId.getText().toString().trim();

        if (bookIsbn.isEmpty() || bookAuthor.isEmpty()
                || title.isEmpty() || borrowed.isEmpty()
                || returned.isEmpty()) {

            Toast.makeText(this, "Complete all library fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (enteredStudentId.isEmpty()) {
            studentId.setError("Student ID is required");
            return;
        }

        dateBorrowed.setError(null);
        dateReturn.setError(null);

        if (!LibraryDateValidator.isValidDate(borrowed)) {
            dateBorrowed.setError("Enter a valid date in yyyy-MM-dd format");
            return;
        }

        if (!LibraryDateValidator.isValidDate(returned)) {
            dateReturn.setError("Enter a valid date in yyyy-MM-dd format");
            return;
        }

        if (!LibraryDateValidator.isReturnDateOnOrAfterBorrowed(
                borrowed, returned)) {

            dateReturn.setError("Return date cannot be before borrowed date");
            return;
        }

        Intent intent = new Intent(this, HostelActivity.class);

        intent.putExtra("student_name", studentName);
        intent.putExtra("student_id",
                enteredStudentId);
        intent.putExtra("registration_number", registrationNumber);
        intent.putExtra("gender", gender);
        intent.putExtra("course", course);
        intent.putExtra("department", department);

        intent.putExtra("isbn", bookIsbn);
        intent.putExtra("author", bookAuthor);
        intent.putExtra("book_title", title);
        intent.putExtra("date_borrowed", borrowed);
        intent.putExtra("date_return", returned);

        startActivity(intent);
    }
}
