package com.nandibasket.fresh;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import java.util.concurrent.TimeUnit;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private String verificationId;
    private TextView otpStatusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        EditText phoneInput = findViewById(R.id.phoneInput);
        EditText otpInput = findViewById(R.id.otpInput);
        Button sendOtpButton = findViewById(R.id.sendOtpButton);
        Button verifyOtpButton = findViewById(R.id.verifyOtpButton);
        otpStatusText = findViewById(R.id.otpStatusText);

        sendOtpButton.setOnClickListener(v -> {
            String rawPhone = phoneInput.getText().toString().trim();
            if (rawPhone.length() != 10) {
                otpStatusText.setText("Enter a valid 10-digit Indian mobile number.");
                return;
            }
            String fullPhone = "+91" + rawPhone;
            otpStatusText.setText("Sending OTP to " + fullPhone + "...");

            PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                    .setPhoneNumber(fullPhone)
                    .setTimeout(60L, TimeUnit.SECONDS)
                    .setActivity(this)
                    .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                        @Override
                        public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                            signInWithCredential(credential);
                        }

                        @Override
                        public void onVerificationFailed(@NonNull FirebaseException e) {
                            otpStatusText.setText("OTP Failed: " + e.getMessage());
                        }

                        @Override
                        public void onCodeSent(@NonNull String verId,
                                               @NonNull PhoneAuthProvider.ForceResendingToken token) {
                            verificationId = verId;
                            otpStatusText.setText("OTP sent to " + fullPhone);
                        }
                    })
                    .build();
            PhoneAuthProvider.verifyPhoneNumber(options);
        });

        verifyOtpButton.setOnClickListener(v -> {
            String code = otpInput.getText().toString().trim();
            if (verificationId == null || code.length() != 6) {
                otpStatusText.setText("Request OTP first and enter the 6-digit code.");
                return;
            }
            PhoneAuthCredential credential = PhoneAuthProvider.getCredential(verificationId, code);
            signInWithCredential(credential);
        });
    }

    private void signInWithCredential(PhoneAuthCredential credential) {
        mAuth.signInWithCredential(credential)
                .addOnSuccessListener(authResult -> {
                    otpStatusText.setText("Verified!");
                    finish();
                })
                .addOnFailureListener(e ->
                        otpStatusText.setText("Invalid OTP: " + e.getMessage()));
    }
}