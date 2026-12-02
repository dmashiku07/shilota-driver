package com.driver.cabiappdriver;

import android.content.Intent;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import androidx.core.content.FileProvider;
import androidx.databinding.DataBindingUtil;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Gravity;
import android.view.ViewGroup;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.driver.cabiappdriver.databinding.ActivityRideCompleteBinding;
import com.driver.utils.ApiClient;
import com.driver.utils.ApiInterface;
import com.driver.utils.Constants;
import com.driver.utils.GetSet;
import com.google.gson.Gson;


import java.util.HashMap;
import java.util.Map;
import java.util.Date;
import java.util.Locale;
import java.text.SimpleDateFormat;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RideCompleteActivity extends BaseActivity implements View.OnClickListener {
    private static final String TAG = RideCompleteActivity.class.getSimpleName();
    static ApiInterface apiInterface;
    String onride_id;
    Map<String, String> rideData;
    ActivityRideCompleteBinding binding;
    boolean fromHistory;
    private static final int SAVE_RECEIPT = 951;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        apiInterface = ApiClient.getClient().create(ApiInterface.class);
        binding = DataBindingUtil.setContentView(this, R.layout.activity_ride_complete);
        onride_id = getIntent().getStringExtra("onride_id");
        fromHistory = getIntent().getBooleanExtra("from_history", false);
        binding.collect.setOnClickListener(this);
        binding.shareReceipt.setOnClickListener(this);
        binding.saveReceipt.setOnClickListener(this);
        binding.blockRider.setOnClickListener(this);
        binding.toolbar.findViewById(R.id.backBtn).setVisibility(View.VISIBLE);
        binding.toolbar.findViewById(R.id.backBtn).setOnClickListener(this);
        if (fromHistory) {
            binding.collect.setVisibility(View.GONE);
            binding.blockRider.setVisibility(View.GONE);
        }

        if (onride_id == null || onride_id.trim().isEmpty()) {
            Toast.makeText(this, getString(R.string.something_wrong), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        completeRideDetail();
    }

    private void setPaymentData() {
        if (rideData != null && !rideData.isEmpty()) {
            renderReceipt(binding.summary);
        }
    }


    public void completeRideDetail() {
        HashMap<String, String> map = new HashMap<>();
        map.put("user_id", GetSet.getUserId());
        map.put("onride_id", onride_id);

        Log.v(TAG, "completeRideDetailParams: " + map);
        Call<Map<String, String>> call3 = apiInterface.completeridedetails(GetSet.getToken(), map);
        call3.enqueue(new Callback<Map<String, String>>() {
            @Override
            public void onResponse(Call<Map<String, String>> call, Response<Map<String, String>> response) {
                try {
                    Log.v(TAG, "completeRideDetailResponse=" + new Gson());
                    rideData = response.body();
                    if (rideData != null && !rideData.isEmpty()) {
                        if (Constants.TRUE.equals(rideData.get("status"))) {
                            setPaymentData();
                        } else {
                            Toast.makeText(getApplicationContext(), rideData.get(Constants.TAG_MESSSAGE) == null
                                    ? getString(R.string.something_wrong)
                                    : rideData.get(Constants.TAG_MESSSAGE), Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    } else {
                        Toast.makeText(getApplicationContext(), getString(R.string.something_wrong), Toast.LENGTH_SHORT).show();
                        finish();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(getApplicationContext(), getString(R.string.something_wrong), Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onFailure(Call<Map<String, String>> call, Throwable t) {
                Log.e(TAG, "completeRideDetailError: " + t.getMessage());
                call.cancel();
            }
        });
    }

    @Override
    public void onClick(View view) {
        if (view.getId() == R.id.backBtn) {
            finish();
        } else if (view.getId() == R.id.collect) {
            if (fromHistory) {
                return;
            }
            payByCash();
            finish();
            Intent intent = new Intent(getApplicationContext(), MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } else if (view.getId() == R.id.blockRider) {
            if (fromHistory) {
                return;
            }
            blockRider();
        } else if (view.getId() == R.id.shareReceipt) {
            shareReceipt();
        } else if (view.getId() == R.id.saveReceipt) {
            if (rideData == null || rideData.isEmpty()) return;
            Intent save = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            save.addCategory(Intent.CATEGORY_OPENABLE);
            save.setType("image/jpeg");
            save.putExtra(Intent.EXTRA_TITLE, "Shilota-receipt-" + onride_id + ".jpg");
            startActivityForResult(save, SAVE_RECEIPT);
        }
    }

    private void shareReceipt() {
        if (rideData == null || rideData.isEmpty()) {
            Toast.makeText(this, getString(R.string.something_wrong), Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File directory = new File(getCacheDir(), "receipts");
            if (!directory.exists() && !directory.mkdirs()) throw new Exception("Cannot create receipt folder");
            File file = new File(directory, "Shilota-receipt-" + onride_id + ".jpg");
            try (OutputStream out = new FileOutputStream(file)) { writeReceipt(out); }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/jpeg");
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_receipt)));
        } catch (Exception e) {
            Toast.makeText(this, "Unable to share receipt", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != SAVE_RECEIPT || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
            if (out == null) throw new Exception("No output stream");
            writeReceipt(out);
            Toast.makeText(this, "Receipt saved", Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, "Unable to save receipt", Toast.LENGTH_LONG).show(); }
    }

    private void writeReceipt(OutputStream output) throws Exception {
        LinearLayout receipt = new LinearLayout(this);
        receipt.setOrientation(LinearLayout.VERTICAL);
        int inset = dp(20);
        receipt.setPadding(inset, inset, inset, inset);
        receipt.setBackgroundColor(Color.WHITE);
        renderReceipt(receipt);
        int width = dp(400);
        receipt.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        receipt.layout(0, 0, width, receipt.getMeasuredHeight());
        Bitmap bitmap = Bitmap.createBitmap(width, receipt.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        receipt.draw(canvas);
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)) throw new Exception("Image creation failed");
        bitmap.recycle();
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private TextView receiptLabel(String text, int size, boolean bold, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private void receiptDivider(LinearLayout target) {
        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(245, 157, 125));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        params.topMargin = dp(10);
        params.bottomMargin = dp(10);
        target.addView(divider, params);
    }

    private void receiptRow(LinearLayout target, String label, String value, boolean highlight) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(4), dp(4), dp(4));
        if (highlight) {
            GradientDrawable background = new GradientDrawable();
            background.setColor(Color.rgb(255, 236, 222));
            background.setCornerRadius(dp(8));
            row.setBackground(background);
        }
        int color = highlight ? Color.rgb(192, 40, 10) : Color.rgb(32, 32, 32);
        int icon = 0;
        if (label.equals("Passenger") || label.equals("Driver")) icon = R.drawable.ic_receipt_person;
        else if (label.equals("Licence plate")) icon = R.drawable.ic_driver_car_marker;
        else if (label.equals("Pickup") || label.equals("Drop-off")) icon = R.drawable.ic_receipt_location;
        else if (label.equals("Distance (km)")) icon = android.R.drawable.ic_menu_compass;
        else if (label.equals("Duration")) icon = R.drawable.ic_receipt_time;
        else if (label.equals("Payment")) icon = R.drawable.ic_receipt_payment;
        if (icon != 0) {
            ImageView image = new ImageView(this);
            image.setImageResource(icon);
            image.setColorFilter(Color.rgb(32, 32, 32));
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(18), dp(18));
            iconParams.rightMargin = dp(8);
            row.addView(image, iconParams);
        }
        TextView left = receiptLabel(label, highlight ? 18 : 14, highlight, color);
        TextView right = receiptLabel(value, highlight ? 18 : 14, highlight, color);
        right.setGravity(Gravity.END);
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f));
        target.addView(row);
    }

    private boolean tollNeedsReview() {
        String status = rideData.get("toll_status");
        return "crossing_unverified".equals(status) || "stops_unverified".equals(status)
                || "route_unavailable".equals(status) || "rate_unavailable".equals(status)
                || "no_configured_tolls".equals(status) || "vehicle_type_unavailable".equals(status);
    }

    private void renderReceipt(LinearLayout target) {
        target.removeAllViews();
        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.app_logo);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        brand.addView(logo, new LinearLayout.LayoutParams(dp(38), dp(48)));
        TextView wordmark = receiptLabel("Shilota", 24, true, Color.rgb(201, 45, 12));
        LinearLayout.LayoutParams wordmarkParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wordmarkParams.leftMargin = dp(8);
        brand.addView(wordmark, wordmarkParams);
        target.addView(brand);
        TextView title = receiptLabel("Receipt " + valueOrDash(onride_id), 18, true, Color.BLACK);
        title.setPadding(0, dp(8), 0, 0);
        target.addView(title);
        target.addView(receiptLabel(formatReceiptDate(rideData.get("drop_time")), 14, false, Color.DKGRAY));
        receiptDivider(target);
        receiptRow(target, "Passenger", valueOrDash(rideData.get("username")), false);
        receiptRow(target, "Driver", valueOrDash(rideData.get("driver_name")), false);
        receiptRow(target, "Licence plate", valueOrDash(rideData.get("license_plate")), false);
        receiptDivider(target);
        receiptRow(target, "Pickup", valueOrDash(rideData.get("pickup_location")), false);
        receiptRow(target, "Drop-off", valueOrDash(rideData.get("drop_location")), false);
        receiptDivider(target);
        receiptRow(target, "Distance (km)", valueOrDash(rideData.get("distance")), false);
        receiptRow(target, "Duration", valueOrDash(rideData.get("duration")), false);
        receiptDivider(target);
        receiptRow(target, "Fare", moneyOrMissing(rideData.get("basefare")), false);
        receiptRow(target, "Booking fee", moneyOrMissing(rideData.get("booking_fee")), false);
        receiptRow(target, "LATRA levy deduction (0.5%)", moneyOrMissing(rideData.get("latra_levy")), false);
        receiptRow(target, "Tolls", moneyOrMissing(rideData.get("toll_fee")), false);
        receiptRow(target, "Total", moneyOrMissing(rideData.get("ride_total")), true);
        if (tollNeedsReview()) target.addView(receiptLabel("Toll unavailable; total excludes toll.", 12, false, Color.DKGRAY));
        receiptRow(target, "Payment", valueOrDash(rideData.get("payment_type")), false);
        receiptDivider(target);
    }

    private String receiptText() {
        return "SHILOTA DRIVER RECEIPT\nReceipt: " + onride_id
                + "\nDate: " + formatReceiptDate(rideData.get("drop_time"))
                + "\nPassenger: " + valueOrDash(rideData.get("username"))
                + "\nDriver: " + valueOrDash(rideData.get("driver_name"))
                + "\nLicence plate: " + valueOrDash(rideData.get("license_plate"))
                + "\nPickup: " + valueOrDash(rideData.get("pickup_location"))
                + "\nDrop-off: " + valueOrDash(rideData.get("drop_location"))
                + "\nDistance (km): " + valueOrDash(rideData.get("distance"))
                + "\nDuration: " + valueOrDash(rideData.get("duration"))
                + "\n\nFare: " + moneyOrMissing(rideData.get("basefare"))
                + "\nBooking fee: " + moneyOrMissing(rideData.get("booking_fee"))
                + "\nLATRA levy deduction: " + moneyOrMissing(rideData.get("latra_levy"))
                + "\nTolls: " + moneyOrMissing(rideData.get("toll_fee"))
                + "\nTotal: " + moneyOrMissing(rideData.get("ride_total"))
                + (tollNeedsReview() ? "\nToll unavailable; total excludes toll." : "")
                + "\nPayment: " + valueOrDash(rideData.get("payment_type"));
    }

    private SpannableString styledReceipt() {
        String content = receiptText();
        SpannableString styled = new SpannableString(content);
        for (String heading : new String[]{"SHILOTA DRIVER RECEIPT", "Receipt:", "Total:"}) {
            int start = content.indexOf(heading);
            if (start >= 0) {
                int end = heading.equals("Total:") ? content.indexOf('\n', start) : start + heading.length();
                if (end < 0) end = content.length();
                styled.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (!heading.equals("Receipt:")) {
                    styled.setSpan(new ForegroundColorSpan(Color.rgb(224, 72, 32)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
        }
        return styled;
    }

    private String moneyOrMissing(String value) {
        return value == null || value.trim().isEmpty() ? "Not recorded" : Constants.currency_symbol + " " + value;
    }

    private String formatReceiptDate(String value) {
        try {
            long timestamp = Long.parseLong(value);
            if (timestamp <= 0) return "Not recorded";
            if (timestamp < 100000000000L) timestamp *= 1000L;
            SimpleDateFormat format = new SimpleDateFormat("EEEE d MMMM yyyy, HH:mm", Locale.ENGLISH);
            format.setTimeZone(java.util.TimeZone.getTimeZone("Africa/Dar_es_Salaam"));
            return format.format(new Date(timestamp));
        } catch (Exception e) { return "Not recorded"; }
    }

    private String valueOrDash(String value) {
        return value == null || value.trim().isEmpty() ? "Not recorded" : value;
    }

    private void blockRider() {
        if (rideData == null || rideData.get("rideuserid") == null) {
            return;
        }
        HashMap<String, String> map = new HashMap<>();
        map.put("user_id", rideData.get("rideuserid"));
        map.put("ride_id", onride_id);
        map.put("reason", "Blocked after completed ride");

        Call<Map<String, String>> call = apiInterface.blockRider(GetSet.getToken(), map);
        call.enqueue(new Callback<Map<String, String>>() {
            @Override
            public void onResponse(Call<Map<String, String>> call, Response<Map<String, String>> response) {
                if (response.body() != null && "true".equals(response.body().get("status"))) {
                    Toast.makeText(getApplicationContext(), getString(R.string.rider_blocked), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, String>> call, Throwable t) {
                call.cancel();
            }
        });
    }


    private void payByCash() {
        HashMap<String, String> map = new HashMap<>();
        map.put("user_id", GetSet.getUserId());
        map.put("amount", rideData.get("ride_total"));
        map.put("onride_id", onride_id);
        map.put("rideuserid", rideData.get("rideuserid"));
        map.put("iswallet", "0");

        Log.v(TAG, "payByCashParams=" + map);
        Call<Map<String, String>> call3 = apiInterface.paybycash(GetSet.getToken(), map);
        call3.enqueue(new Callback<Map<String, String>>() {
            @Override
            public void onResponse(Call<Map<String, String>> call, Response<Map<String, String>> response) {
            }

            @Override
            public void onFailure(Call<Map<String, String>> call, Throwable t) {
                call.cancel();
            }
        });
    }
}
