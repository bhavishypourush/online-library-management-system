package com.library.service;

import com.library.dao.ReportDao;
import com.library.dao.TransactionDao;
import com.library.model.DashboardStats;
import com.library.util.AppException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class ReportService {
    private final ReportDao reportDao;
    private final TransactionDao transactionDao;

    public ReportService() {
        this(new ReportDao(), new TransactionDao());
    }

    public ReportService(ReportDao reportDao, TransactionDao transactionDao) {
        this.reportDao = reportDao;
        this.transactionDao = transactionDao;
    }

    public Map<String, Object> getAdminDashboard() {
        try {
            DashboardStats stats = reportDao.getDashboardStats();
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("stats", stats);
            res.put("categories", reportDao.getInventoryByCategory());
            res.put("recentTransactions", transactionDao.findAll(null, "ALL", null, 8, 0));
            return res;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to load dashboard statistics");
        }
    }

    public Map<String, Object> getReports(LocalDate from, LocalDate to) {
        LocalDate safeTo = to != null ? to : LocalDate.now();
        LocalDate safeFrom = from != null ? from : safeTo.minusDays(30);
        if (safeFrom.isAfter(safeTo)) {
            throw new AppException(400, "Start date cannot be after end date");
        }
        try {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("stats", reportDao.getDashboardStats());
            res.put("inventoryByCategory", reportDao.getInventoryByCategory());
            res.put("mostBorrowedBooks", reportDao.getMostBorrowedBooks(10));
            res.put("periodTransactions", reportDao.getTransactionsInPeriod(safeFrom, safeTo));
            res.put("from", safeFrom.toString());
            res.put("to", safeTo.toString());
            return res;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to generate reports");
        }
    }
}
