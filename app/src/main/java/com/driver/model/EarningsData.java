package com.driver.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;

public class EarningsData {
    @SerializedName("status") public String status;
    @SerializedName("message") public String message;
    @SerializedName("summary") public Summary summary;
    @SerializedName("payouts") public ArrayList<Payout> payouts = new ArrayList<>();
    @SerializedName("receipts") public ArrayList<Receipt> receipts = new ArrayList<>();

    public static class Summary {
        @SerializedName("completedRides") public int completedRides;
        @SerializedName("grossEarnings") public double grossEarnings;
        @SerializedName("cashCollected") public double cashCollected;
        @SerializedName("onlineEarnings") public double onlineEarnings;
        @SerializedName("driverCredit") public double driverCredit;
        @SerializedName("amountAwaitingSettlement") public double amountAwaitingSettlement;
    }

    public static class Payout {
        @SerializedName("id") public String id;
        @SerializedName("amount") public double amount;
        @SerializedName("rideCount") public int rideCount;
        @SerializedName("paymentMethod") public String paymentMethod;
        @SerializedName("status") public String status;
        @SerializedName("createdAt") public String createdAt;
    }

    public static class Receipt {
        @SerializedName("id") public String id;
        @SerializedName("rideId") public String rideId;
        @SerializedName("amount") public double amount;
        @SerializedName("paymentMethod") public String paymentMethod;
        @SerializedName("status") public String status;
        @SerializedName("directToDriver") public boolean directToDriver;
        @SerializedName("paidAt") public String paidAt;
        @SerializedName("breakdown") public Breakdown breakdown;
    }

    public static class Breakdown {
        @SerializedName("fare") public Double fare;
        @SerializedName("bookingFee") public Double bookingFee;
        @SerializedName("tollFee") public Double tollFee;
        @SerializedName("latraLevy") public Double latraLevy;
    }
}
