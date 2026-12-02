package com.driver.cabiappdriver;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.driver.model.EarningsData;
import com.driver.utils.ApiClient;
import com.driver.utils.ApiInterface;
import com.driver.utils.Constants;
import com.driver.utils.GetSet;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EarningsActivity extends BaseActivity implements View.OnClickListener {
    private TextView rangeLabel, todayButton, weekButton, monthButton, grossEarnings, cashCollected, onlineEarnings, completedRides, driverCredit, awaitingSettlement;
    private LinearLayout payoutsContainer, receiptsContainer;
    private View progress;
    private ApiInterface api;
    private int selectedDays = 1;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_earnings);
        api = ApiClient.getClient().create(ApiInterface.class);
        findViewById(R.id.backBtn).setVisibility(View.VISIBLE);
        findViewById(R.id.backBtn).setOnClickListener(this);
        rangeLabel = findViewById(R.id.rangeLabel); todayButton = findViewById(R.id.todayButton); weekButton = findViewById(R.id.weekButton); monthButton = findViewById(R.id.monthButton);
        grossEarnings = findViewById(R.id.grossEarnings); cashCollected = findViewById(R.id.cashCollected); onlineEarnings = findViewById(R.id.onlineEarnings); completedRides = findViewById(R.id.completedRides); driverCredit = findViewById(R.id.driverCredit); awaitingSettlement = findViewById(R.id.awaitingSettlement);
        payoutsContainer = findViewById(R.id.payoutsContainer); receiptsContainer = findViewById(R.id.receiptsContainer); progress = findViewById(R.id.progress);
        todayButton.setOnClickListener(this); weekButton.setOnClickListener(this); monthButton.setOnClickListener(this); findViewById(R.id.openRideHistory).setOnClickListener(this);
        loadEarnings();
    }

    private String dateForDaysAgo(int daysAgo) {
        Calendar calendar = Calendar.getInstance(); calendar.add(Calendar.DAY_OF_YEAR, -daysAgo);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.getTime());
    }
    private String money(double amount) { return Constants.currency_symbol + " " + String.format(Locale.US, "%,.2f", amount); }
    private void addEmpty(LinearLayout container, String text) { TextView row = row(text, ""); container.addView(row); }
    private TextView row(String headline, String detail) {
        TextView item = new TextView(this); item.setBackgroundResource(R.drawable.driver_card); item.setPadding(28, 24, 28, 24);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); params.setMargins(0, 10, 0, 0); item.setLayoutParams(params);
        item.setText(headline + (detail.isEmpty() ? "" : "\n" + detail)); item.setTextColor(getResources().getColor(R.color.textPrimary)); item.setTextSize(15); return item;
    }
    private void loadEarnings() {
        progress.setVisibility(View.VISIBLE);
        int startOffset = selectedDays == 1 ? 0 : selectedDays - 1;
        String from = dateForDaysAgo(startOffset), to = dateForDaysAgo(0);
        rangeLabel.setText(selectedDays == 1 ? "Today" : "Last " + selectedDays + " days");
        api.getEarnings(GetSet.getToken(), GetSet.getUserId(), from, to).enqueue(new Callback<EarningsData>() {
            @Override public void onResponse(Call<EarningsData> call, Response<EarningsData> response) {
                progress.setVisibility(View.GONE);
                EarningsData data = response.body();
                if (response.isSuccessful() && data != null && "true".equals(data.status) && data.summary != null) render(data);
                else showFailure();
            }
            @Override public void onFailure(Call<EarningsData> call, Throwable t) { progress.setVisibility(View.GONE); showFailure(); }
        });
    }
    private void render(EarningsData data) {
        grossEarnings.setText(money(data.summary.grossEarnings)); cashCollected.setText("Cash: " + money(data.summary.cashCollected)); onlineEarnings.setText("Online: " + money(data.summary.onlineEarnings));
        completedRides.setText("Completed rides: " + data.summary.completedRides); driverCredit.setText("Driver credit: " + money(data.summary.driverCredit)); awaitingSettlement.setText("Awaiting settlement: " + money(data.summary.amountAwaitingSettlement));
        payoutsContainer.removeAllViews(); if (data.payouts.isEmpty()) addEmpty(payoutsContainer, "No payout records for this driver yet.");
        for (EarningsData.Payout payout : data.payouts) payoutsContainer.addView(row(money(payout.amount) + " • " + safe(payout.status), "Rides: " + payout.rideCount + " • " + safe(payout.paymentMethod) + dated(payout.createdAt)));
        receiptsContainer.removeAllViews(); if (data.receipts.isEmpty()) addEmpty(receiptsContainer, "No completed payment receipts in this period.");
        for (EarningsData.Receipt receipt : data.receipts) {
            EarningsData.Breakdown b = receipt.breakdown;
            String details = "Status: " + safe(receipt.status) + (receipt.directToDriver ? " • Paid directly to driver" : "") + (receipt.rideId == null ? "" : " • Ride " + receipt.rideId) + dated(receipt.paidAt)
                    + "\nFare: " + recordedMoney(b == null ? null : b.fare)
                    + "  •  Booking fee: " + recordedMoney(b == null ? null : b.bookingFee)
                    + "\nTolls: " + recordedMoney(b == null ? null : b.tollFee)
                    + "  •  LATRA levy: " + recordedMoney(b == null ? null : b.latraLevy);
            receiptsContainer.addView(row(money(receipt.amount) + " • " + safe(receipt.paymentMethod), details));
        }
    }
    private String recordedMoney(Double value) { return value == null ? "Not recorded" : money(value); }
    private String safe(String value) { return value == null || value.trim().isEmpty() ? "Not recorded" : value; }
    private String dated(String value) { return value == null || value.trim().isEmpty() ? "" : " • " + (value.length() >= 10 ? value.substring(0, 10) : value); }
    private void showFailure() { payoutsContainer.removeAllViews(); receiptsContainer.removeAllViews(); addEmpty(payoutsContainer, "Unable to load earnings. Please try again."); addEmpty(receiptsContainer, "Unable to load payment receipts. Please try again."); }
    @Override public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.backBtn) { finish(); return; }
        if (id == R.id.openRideHistory) { startActivity(new Intent(this, RideActivity.class)); return; }
        if (id == R.id.todayButton) selectedDays = 1; else if (id == R.id.weekButton) selectedDays = 7; else if (id == R.id.monthButton) selectedDays = 30; else return;
        loadEarnings();
    }
}
