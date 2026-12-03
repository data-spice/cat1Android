
package com.example.studentregistrationschool;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class HostelActivity extends AppCompatActivity {

    EditText hostelStudentId;
    Spinner hostelLocation, roomType;
    RadioGroup sharingGroup;
    Button nextPayment;

    Intent studentData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hostel);

        hostelStudentId = findViewById(R.id.hostelStudentId);
        hostelLocation = findViewById(R.id.hostelLocation);
        roomType = findViewById(R.id.roomType);
        sharingGroup = findViewById(R.id.sharingGroup);
        nextPayment = findViewById(R.id.nextPayment);

        studentData = getIntent();

        hostelStudentId.setText(
                studentData.getStringExtra("student_id"));

        String[] locations = {
                "Select Location",
                "Main Campus",
                "Town Campus",
                "Other"
        };

        String[] rooms = {
                "Select Room Type",
                "Bedsitter",
                "One Bedroom",
                "Two Bedroom",
                "Shared Room"
        };

        setSpinner(hostelLocation, locations);
        setSpinner(roomType, rooms);

        nextPayment.setOnClickListener(v -> continueToPayment());
    }

    private void setSpinner(Spinner spinner, String[] values) {

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                values
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spinner.setAdapter(adapter);
    }

    private void continueToPayment() {

        if (hostelLocation.getSelectedItemPosition() == 0 ||
                roomType.getSelectedItemPosition() == 0) {

            Toast.makeText(this, "Select hostel and room type",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int selected = sharingGroup.getCheckedRadioButtonId();

        if (selected == -1) {
            Toast.makeText(this, "Select sharing preference",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String sharing = selected == R.id.sharable
                ? "Sharable" : "Not Sharable";

        Intent intent = new Intent(this, FeePaymentActivity.class);

        // Forward all existing student information
        intent.putExtras(studentData.getExtras());

        intent.putExtra("hostel_location",
                hostelLocation.getSelectedItem().toString());

        intent.putExtra("room_type",
                roomType.getSelectedItem().toString());

        intent.putExtra("sharing", sharing);

        startActivity(intent);
    }
}
