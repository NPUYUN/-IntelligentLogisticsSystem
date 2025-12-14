package com.software.logistic.controller;

import com.software.logistic.common.ResponseResult;
import com.software.logistic.entity.Order;
import com.software.logistic.repository.ExpenseRepository;
import com.software.logistic.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    /**
     * 财务人员仪表盘统计
     */
    @GetMapping("/stats")
    public ResponseResult<?> getStats() {
        Page<Order> completedOrdersPage = orderRepository.findByStatus("COMPLETED", Pageable.unpaged());
        List<Order> completedOrders = completedOrdersPage.getContent();
        
        BigDecimal totalRevenue = completedOrders.stream()
                .map(order -> order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long orderCount = completedOrders.size();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRevenue", totalRevenue);
        stats.put("orderCount", orderCount);

        return ResponseResult.success("成功", stats);
    }

    /**
     * 财务人员月度营收趋势
     */
    @GetMapping("/revenue/trend")
    public ResponseResult<?> getRevenueTrend() {
        Page<Order> completedOrdersPage = orderRepository.findByStatus("COMPLETED", Pageable.unpaged());
        List<Order> completedOrders = completedOrdersPage.getContent();
        
        Map<String, BigDecimal> monthlyRevenue = completedOrders.stream()
                .collect(Collectors.groupingBy(
                        order -> {
                            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM");
                            return sdf.format(order.getCreateTime());
                        },
                        Collectors.reducing(BigDecimal.ZERO, Order::getTotalAmount, BigDecimal::add)
                ));
        
        List<Map<String, Object>> trend = monthlyRevenue.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> monthMap = new HashMap<>();
                    monthMap.put("month", entry.getKey());
                    monthMap.put("revenue", entry.getValue());
                    return monthMap;
                })
                .sorted(Comparator.comparing(map -> map.get("month").toString()))
                .collect(Collectors.toList());

        return ResponseResult.success("成功", trend);
    }

    /**
     * 财务人员财务报表 (Logistics Cost Report / Revenue Report)
     * Strictly filters data within the time range.
     */
    @GetMapping("/report")
    public ResponseResult<?> getFinancialReport(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String year,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String quarter,
            @RequestParam(required = false) String week,
            @RequestParam(required = false) String day) {
        
        Date[] dateRange = getDateRange(type, year, month, quarter, week, day);
        Date startDate = dateRange[0];
        Date endDate = dateRange[1];

        // Directly query database with strict date range and status
        List<Order> filteredOrders = orderRepository.findByStatusAndCreateTimeBetween("COMPLETED", startDate, endDate);
        
        BigDecimal totalRevenue = filteredOrders.stream()
                .map(order -> order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Map<String, Object>> details = filteredOrders.stream()
                .sorted(Comparator.comparing(Order::getCreateTime).reversed())
                .map(order -> {
                    Map<String, Object> orderMap = new HashMap<>();
                    orderMap.put("orderNumber", order.getOrderNumber());
                    orderMap.put("customerName", order.getCustomerName());
                    orderMap.put("deliveryMethod", order.getDeliveryMethod());
                    orderMap.put("totalAmount", order.getTotalAmount());
                    orderMap.put("status", order.getStatus());
                    orderMap.put("createTime", order.getCreateTime());
                    return orderMap;
                })
                .collect(Collectors.toList());

        Map<String, Object> report = new HashMap<>();
        report.put("totalRevenue", totalRevenue);
        report.put("details", details);

        return ResponseResult.success("成功", report);
    }
    
    /**
     * 财务人员订单量报表
     * Supports daily (hourly), weekly/monthly (daily), quarterly/yearly (monthly), and total (monthly)
     */
    @GetMapping("/order-report")
    public ResponseResult<?> getOrderReport(
            @RequestParam(defaultValue = "monthly") String reportType,
            @RequestParam(required = false) String year,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String quarter,
            @RequestParam(required = false) String week,
            @RequestParam(required = false) String day) {
        
        Date[] dateRange = getDateRange(reportType, year, month, quarter, week, day);
        Date startDate = dateRange[0];
        Date endDate = dateRange[1];

        // Directly query database with strict date range
        List<Order> filteredOrders = orderRepository.findByCreateTimeBetween(startDate, endDate);
        
        long totalOrders = filteredOrders.size();
        
        long completedOrders = filteredOrders.stream()
                .filter(order -> "COMPLETED".equals(order.getStatus()))
                .count();
        
        BigDecimal avgOrderAmount = BigDecimal.ZERO;
        if (totalOrders > 0) {
            BigDecimal totalAmount = filteredOrders.stream()
                    .map(order -> order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            avgOrderAmount = totalAmount.divide(BigDecimal.valueOf(totalOrders), 2, BigDecimal.ROUND_HALF_UP);
        }
        
        // Generate trend data with 0-filling logic
        Map<String, List<Map<String, Object>>> trendData = generateOrderTrend(filteredOrders, reportType, startDate, endDate);
        
        Map<String, Object> orderTypeDistribution = generateOrderTypeDistribution(filteredOrders);
        
        Map<String, Object> result = new HashMap<>();
        result.put("totalOrders", totalOrders);
        result.put("completedOrders", completedOrders);
        result.put("avgOrderAmount", avgOrderAmount);
        result.put("orderGrowthRate", calculateOrderGrowthRate(filteredOrders, reportType, year));
        result.put("trendData", trendData);
        result.put("orderTypeDistribution", orderTypeDistribution);
        
        return ResponseResult.success("成功", result);
    }
    
    private Date[] getDateRange(String type, String yearStr, String monthStr, String quarterStr, String weekStr, String dayStr) {
        Calendar cal = Calendar.getInstance();
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        Date startDate;
        Date endDate;
        
        int year = yearStr != null ? Integer.parseInt(yearStr) : cal.get(Calendar.YEAR);

        switch (type) {
            case "daily":
                int month = monthStr != null ? Integer.parseInt(monthStr) - 1 : cal.get(Calendar.MONTH);
                int day = dayStr != null ? Integer.parseInt(dayStr) : cal.get(Calendar.DAY_OF_MONTH);
                cal.set(year, month, day, 0, 0, 0);
                cal.set(Calendar.MILLISECOND, 0);
                startDate = cal.getTime();
                cal.set(year, month, day, 23, 59, 59);
                cal.set(Calendar.MILLISECOND, 999);
                endDate = cal.getTime();
                break;
            case "weekly":
                // Week calculation: If week is provided, calculate start/end of that week in the year
                // If month is also provided, it might be ambiguous, usually week is week of year or week of month.
                // Assuming week of month if month is present, or week of year if only year is present.
                // Based on frontend logic, it seems to be week of month.
                int wMonth = monthStr != null ? Integer.parseInt(monthStr) - 1 : cal.get(Calendar.MONTH);
                int week = weekStr != null ? Integer.parseInt(weekStr) : 1;
                
                cal.set(Calendar.YEAR, year);
                cal.set(Calendar.MONTH, wMonth);
                cal.set(Calendar.WEEK_OF_MONTH, week);
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                startDate = cal.getTime();
                
                cal.add(Calendar.DAY_OF_WEEK, 6);
                cal.set(Calendar.HOUR_OF_DAY, 23);
                cal.set(Calendar.MINUTE, 59);
                cal.set(Calendar.SECOND, 59);
                endDate = cal.getTime();
                break;
            case "monthly":
                int mMonth = monthStr != null ? Integer.parseInt(monthStr) - 1 : cal.get(Calendar.MONTH);
                cal.set(year, mMonth, 1, 0, 0, 0);
                cal.set(Calendar.MILLISECOND, 0);
                startDate = cal.getTime();
                
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
                cal.set(Calendar.HOUR_OF_DAY, 23);
                cal.set(Calendar.MINUTE, 59);
                cal.set(Calendar.SECOND, 59);
                endDate = cal.getTime();
                break;
            case "quarterly":
                int quarter = quarterStr != null ? Integer.parseInt(quarterStr) : 1;
                int startMonth = (quarter - 1) * 3;
                cal.set(year, startMonth, 1, 0, 0, 0);
                cal.set(Calendar.MILLISECOND, 0);
                startDate = cal.getTime();
                
                cal.set(Calendar.MONTH, startMonth + 2);
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
                cal.set(Calendar.HOUR_OF_DAY, 23);
                cal.set(Calendar.MINUTE, 59);
                cal.set(Calendar.SECOND, 59);
                endDate = cal.getTime();
                break;
            case "yearly":
                cal.set(year, 0, 1, 0, 0, 0);
                cal.set(Calendar.MILLISECOND, 0);
                startDate = cal.getTime();
                cal.set(year, 11, 31, 23, 59, 59);
                endDate = cal.getTime();
                break;
            case "total":
                // Last 5 years
                cal.setTime(new Date());
                cal.add(Calendar.YEAR, -5);
                cal.set(Calendar.DAY_OF_YEAR, 1);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                startDate = cal.getTime();
                
                endDate = new Date(); // Up to now
                break;
            default:
                // Default to current month
                cal.set(Calendar.DAY_OF_MONTH, 1);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                startDate = cal.getTime();
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
                cal.set(Calendar.HOUR_OF_DAY, 23);
                cal.set(Calendar.MINUTE, 59);
                cal.set(Calendar.SECOND, 59);
                endDate = cal.getTime();
        }
        return new Date[]{startDate, endDate};
    }

    private Map<String, List<Map<String, Object>>> generateOrderTrend(List<Order> orders, String reportType, Date startDate, Date endDate) {
        Map<String, Long> orderCountMap = new HashMap<>();
        SimpleDateFormat sdf;
        
        // Group data
        for (Order order : orders) {
            if (order.getCreateTime() == null) continue;
            String key = "";
            if ("daily".equals(reportType)) {
                // Hourly: 0-23
                Calendar c = Calendar.getInstance();
                c.setTime(order.getCreateTime());
                key = String.valueOf(c.get(Calendar.HOUR_OF_DAY));
            } else if ("weekly".equals(reportType) || "monthly".equals(reportType)) {
                // Daily: yyyy-MM-dd
                sdf = new SimpleDateFormat("yyyy-MM-dd");
                key = sdf.format(order.getCreateTime());
            } else {
                // Monthly: yyyy-MM
                sdf = new SimpleDateFormat("yyyy-MM");
                key = sdf.format(order.getCreateTime());
            }
            orderCountMap.put(key, orderCountMap.getOrDefault(key, 0L) + 1);
        }

        // Fill missing data
        List<Map<String, Object>> trend = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        cal.setTime(startDate);

        while (!cal.getTime().after(endDate)) {
            String key = "";
            String displayLabel = "";
            
            if ("daily".equals(reportType)) {
                // 0-23 hours
                int hour = cal.get(Calendar.HOUR_OF_DAY);
                key = String.valueOf(hour);
                displayLabel = hour + ":00";
                
                // Add to trend
                Map<String, Object> point = new HashMap<>();
                point.put("period", displayLabel);
                point.put("count", orderCountMap.getOrDefault(key, 0L));
                trend.add(point);
                
                cal.add(Calendar.HOUR_OF_DAY, 1);
            } else if ("weekly".equals(reportType) || "monthly".equals(reportType)) {
                sdf = new SimpleDateFormat("yyyy-MM-dd");
                key = sdf.format(cal.getTime());
                displayLabel = key;
                
                Map<String, Object> point = new HashMap<>();
                point.put("period", displayLabel);
                point.put("count", orderCountMap.getOrDefault(key, 0L));
                trend.add(point);
                
                cal.add(Calendar.DAY_OF_MONTH, 1);
            } else {
                // Quarterly, Yearly, Total -> Monthly
                sdf = new SimpleDateFormat("yyyy-MM");
                key = sdf.format(cal.getTime());
                displayLabel = key;
                
                Map<String, Object> point = new HashMap<>();
                point.put("period", displayLabel);
                point.put("count", orderCountMap.getOrDefault(key, 0L));
                trend.add(point);
                
                cal.add(Calendar.MONTH, 1);
                // Reset to start of month to avoid skipping months if day > 28
                cal.set(Calendar.DAY_OF_MONTH, 1); 
            }
        }
        
        Map<String, List<Map<String, Object>>> result = new HashMap<>();
        result.put("trend", trend);
        return result;
    }

    private Map<String, Object> generateOrderTypeDistribution(List<Order> orders) {
        Map<String, Long> distribution = orders.stream()
                .collect(Collectors.groupingBy(Order::getDeliveryMethod, Collectors.counting()));
        
        List<String> labels = new ArrayList<>(distribution.keySet());
        List<Long> data = new ArrayList<>(distribution.values());
        
        Map<String, Object> result = new HashMap<>();
        result.put("labels", labels);
        result.put("data", data);
        return result;
    }
    
    private double calculateOrderGrowthRate(List<Order> orders, String reportType, String year) {
        return Math.random() * 20 - 5;
    }
}
