
package com.example.studentregistrationschool;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    EditText fullName, idNumber, regNumber;
    RadioGroup genderGroup;
    Spinner courseSpinner, departmentSpinner;
    Button registerButton;
    TextView connectivityStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Connect Java variables to XML views
        fullName = findViewById(R.id.fullName);
        idNumber = findViewById(R.id.idNumber);
        regNumber = findViewById(R.id.regNumber);

        genderGroup = findViewById(R.id.genderGroup);

        courseSpinner = findViewById(R.id.courseSpinner);
        departmentSpinner = findViewById(R.id.departmentSpinner);

        registerButton = findViewById(R.id.registerButton);
        connectivityStatus = findViewById(R.id.connectivityStatus);

        // Populate dropdowns
        String[] courses = {
                "Select Course",
                "BSc Computer Science",
                "BSc Information Technology",
                "BSc Mathematics",
                "BSc Electrical Engineering",
                "BSc Mechanical Engineering"
        };

        String[] departments = {
                "Select Department",
                "Computer Science",
                "Information Technology",
                "Mathematics",
                "Electrical Engineering",
                "Mechanical Engineering"
        };

        ArrayAdapter<String> courseAdapter =
                new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_item, courses);

        courseAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        courseSpinner.setAdapter(courseAdapter);

        ArrayAdapter<String> departmentAdapter =
                new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_item, departments);

        departmentAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        departmentSpinner.setAdapter(departmentAdapter);

        registerButton.setOnClickListener(v -> registerStudent());
        findViewById(R.id.summariesButton).setOnClickListener(
                v -> startActivity(new Intent(this, SummaryActivity.class)));
    }

    @Override protected void onResume() {
        super.onResume();
        boolean online = NetworkUtils.isOnline(this);
        int waiting = RegistrationStore.get(this).pendingSyncCount();
        if (online) {
            connectivityStatus.setText(!FirebaseConfiguration.isConfigured()
                    ? "Online • Firebase setup is required for cloud sync"
                    : waiting == 0
                    ? "Online • registrations are up to date"
                    : "Online • " + waiting + " registration(s) waiting to sync");
            SyncScheduler.enqueue(this);
        } else {
            connectivityStatus.setText("Offline • you can continue and data will be saved on this device");
        }
    }

    private void registerStudent() {

        String name = fullName.getText().toString().trim();
        String id = idNumber.getText().toString().trim();
        String reg = regNumber.getText().toString().trim();

        int selectedGender = genderGroup.getCheckedRadioButtonId();

        String course = courseSpinner.getSelectedItem().toString();
        String department = departmentSpinner.getSelectedItem().toString();

        if (name.isEmpty() || id.isEmpty() || reg.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (!id.matches("\\d{5,12}")) {
            idNumber.setError("Enter a valid ID number");
            return;
        }

        if (selectedGender == -1) {
            Toast.makeText(this, "Please select gender",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (courseSpinner.getSelectedItemPosition() == 0 ||
                departmentSpinner.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Select course and department",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String gender = selectedGender == R.id.male ? "Male" : "Female";

        // Pass student information to the next activity
        Intent intent = new Intent(MainActivity.this,
                LibraryActivity.class);

        intent.putExtra("student_name", name);
        intent.putExtra("student_id", id);
        intent.putExtra("registration_number", reg);
        intent.putExtra("gender", gender);
        intent.putExtra("course", course);
        intent.putExtra("department", department);

        startActivity(intent);
    }
}
