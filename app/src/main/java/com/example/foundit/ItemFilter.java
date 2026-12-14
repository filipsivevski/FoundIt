package com.example.foundit;

public class ItemFilter {
    public String query = "";
    public String category = null;
    public int days = 0;

    public boolean isActive() {
        return !query.isEmpty() || category != null || days > 0;
    }

    public String describe() {
        StringBuilder sb = new StringBuilder();
        if (category != null) sb.append(category);
        if (days > 0) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append("last ").append(days).append(" days");
        }
        return sb.length() == 0 ? null : sb.toString();
    }
}