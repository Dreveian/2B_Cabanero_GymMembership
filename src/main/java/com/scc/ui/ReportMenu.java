package com.scc.ui;

import com.scc.dao.ReportDao;
import com.scc.util.TablePrinter;

public class ReportMenu {
    private final ReportDao reportDao;

    public ReportMenu(ReportDao reportDao) {
        this.reportDao = reportDao;
    }

    public void display() {
        TablePrinter.print("SUMMARY",
                new String[]{"TOTAL PAYMENTS", "TOTAL REVENUE (PHP)", "CHECK-INS TODAY"},
                reportDao.totals());
        TablePrinter.print("MEMBERS BY STATUS", new String[]{"STATUS", "COUNT"},
                reportDao.membersByStatus());
        TablePrinter.print("REVENUE BY PLAN", new String[]{"PLAN", "PAYMENTS", "REVENUE (PHP)"},
                reportDao.revenueByPlan());
    }
}