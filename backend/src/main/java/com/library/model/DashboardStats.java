package com.library.model;

import java.math.BigDecimal;

public class DashboardStats {
    private long totalBooks;
    private long totalCopies;
    private long availableCopies;
    private long totalMembers;
    private long activeMembers;
    private long currentlyIssued;
    private long overdueTransactions;
    private BigDecimal totalFines;

    public long getTotalBooks() { return totalBooks; }
    public void setTotalBooks(long totalBooks) { this.totalBooks = totalBooks; }
    public long getTotalCopies() { return totalCopies; }
    public void setTotalCopies(long totalCopies) { this.totalCopies = totalCopies; }
    public long getAvailableCopies() { return availableCopies; }
    public void setAvailableCopies(long availableCopies) { this.availableCopies = availableCopies; }
    public long getTotalMembers() { return totalMembers; }
    public void setTotalMembers(long totalMembers) { this.totalMembers = totalMembers; }
    public long getActiveMembers() { return activeMembers; }
    public void setActiveMembers(long activeMembers) { this.activeMembers = activeMembers; }
    public long getCurrentlyIssued() { return currentlyIssued; }
    public void setCurrentlyIssued(long currentlyIssued) { this.currentlyIssued = currentlyIssued; }
    public long getOverdueTransactions() { return overdueTransactions; }
    public void setOverdueTransactions(long overdueTransactions) { this.overdueTransactions = overdueTransactions; }
    public BigDecimal getTotalFines() { return totalFines; }
    public void setTotalFines(BigDecimal totalFines) { this.totalFines = totalFines; }
}
