package com.relief.service;

import com.relief.model.Report2Row;
import com.relief.model.Site;
import com.relief.util.DatabaseUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Member2Service {
    private final DatabaseUtil dbUtil = new DatabaseUtil();

    // CREATE: Register a new receiving site
    public boolean addSite(Site site) throws SQLException {
        String sql = "INSERT INTO sites (siteref, sitename, sitetype, brgycode, brgyname, " +
                     "citycode, cityname, address, contact, phone, sitestat) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, site.getSiteRef());
            ps.setString(2, site.getSiteName());
            ps.setString(3, site.getSiteType());
            ps.setString(4, site.getBrgyCode());
            ps.setString(5, site.getBrgyName());
            ps.setString(6, site.getCityCode());
            ps.setString(7, site.getCityName());
            ps.setString(8, site.getAddress());
            ps.setString(9, site.getContact());
            ps.setString(10, site.getPhone());
            ps.setString(11, site.getSiteStat() != null ? site.getSiteStat() : "Active");
            return ps.executeUpdate() > 0;
        }
    }

    // READ / SEARCH: Search across all required site attributes
    public List<Site> searchSites(String keyword, String siteType, String siteStat) throws SQLException {
        List<Site> results = new ArrayList<>();
        String sql = "SELECT * FROM sites WHERE " +
                     "(? IS NULL OR ? = '' OR siteref LIKE ? OR sitename LIKE ? OR " +
                     "brgycode LIKE ? OR brgyname LIKE ? OR citycode LIKE ? OR cityname LIKE ? OR " +
                     "address LIKE ? OR contact LIKE ?) " +
                     "AND (? IS NULL OR ? = '' OR sitetype = ?) " +
                     "AND (? IS NULL OR ? = '' OR sitestat = ?) " +
                     "ORDER BY siteref ASC";

        try (Connection conn = dbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
            ps.setString(1, keyword);
            ps.setString(2, keyword);
            for (int i = 3; i <= 10; i++) {
                ps.setString(i, pattern);
            }
            ps.setString(11, siteType);
            ps.setString(12, siteType);
            ps.setString(13, siteType);
            ps.setString(14, siteStat);
            ps.setString(15, siteStat);
            ps.setString(16, siteStat);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRowToSite(rs));
                }
            }
        }
        return results;
    }

    public Site getSiteByRef(String siteRef) throws SQLException {
        String sql = "SELECT * FROM sites WHERE siteref = ?";
        try (Connection conn = dbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, siteRef);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToSite(rs);
                }
            }
        }
        return null;
    }

    // UPDATE: Includes Optimistic Locking / Stale-Write Protection
    public boolean updateSite(Site original, Site updated) throws SQLException {
        String sql = "UPDATE sites SET sitename = ?, sitetype = ?, brgycode = ?, brgyname = ?, " +
                     "citycode = ?, cityname = ?, address = ?, contact = ?, phone = ?, sitestat = ? " +
                     "WHERE siteid = ? " +
                     "AND sitename = ? AND sitetype = ? AND brgycode = ? AND brgyname = ? " +
                     "AND citycode = ? AND cityname = ? AND address = ? AND contact = ? " +
                     "AND phone = ? AND sitestat = ?";

        try (Connection conn = dbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // New values
            ps.setString(1, updated.getSiteName());
            ps.setString(2, updated.getSiteType());
            ps.setString(3, updated.getBrgyCode());
            ps.setString(4, updated.getBrgyName());
            ps.setString(5, updated.getCityCode());
            ps.setString(6, updated.getCityName());
            ps.setString(7, updated.getAddress());
            ps.setString(8, updated.getContact());
            ps.setString(9, updated.getPhone());
            ps.setString(10, updated.getSiteStat());

            // Original values for stale-write check
            ps.setInt(11, original.getSiteId());
            ps.setString(12, original.getSiteName());
            ps.setString(13, original.getSiteType());
            ps.setString(14, original.getBrgyCode());
            ps.setString(15, original.getBrgyName());
            ps.setString(16, original.getCityCode());
            ps.setString(17, original.getCityName());
            ps.setString(18, original.getAddress());
            ps.setString(19, original.getContact());
            ps.setString(20, original.getPhone());
            ps.setString(21, original.getSiteStat());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Stale-write detected: This site was modified or deleted by another user. Reload and try again.");
            }
            return true;
        }
    }

    // DELETE: Protected delete (blocks deletion if any dispatch exists)
    public boolean deleteSite(int siteId) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM dispatches WHERE siteid = ?";
        String deleteSql = "DELETE FROM sites WHERE siteid = ?";

        try (Connection conn = dbUtil.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
                checkPs.setInt(1, siteId);
                try (ResultSet rs = checkPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        conn.rollback();
                        throw new SQLException("Cannot delete site: Existing dispatches reference this site. Set status to 'TemporaryClosed' or 'Inactive' instead.");
                    }
                }
            }

            try (PreparedStatement delPs = conn.prepareStatement(deleteSql)) {
                delPs.setInt(1, siteId);
                int deleted = delPs.executeUpdate();
                conn.commit();
                return deleted > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // REPORT 2: Dispatch Planning Activity by Site
    public List<Report2Row> getDispatchPlanningReport(LocalDate startDate, LocalDate endDate,
                                                      String siteStatFilter, int minDispatches) throws SQLException {
        List<Report2Row> report = new ArrayList<>();
        String sql = "SELECT s.siteref, s.sitename, s.sitetype, s.sitestat, " +
                     "s.brgycode, s.brgyname, s.citycode, s.cityname, " +
                     "COUNT(d.dispid) AS dispatch_count, " +
                     "MIN(d.created) AS earliest_created, " +
                     "MAX(d.created) AS latest_created " +
                     "FROM sites s " +
                     "LEFT JOIN dispatches d ON s.siteid = d.siteid " +
                     "AND d.created >= ? AND d.created < ? " +
                     "WHERE (? IS NULL OR ? = '' OR s.sitestat = ?) " +
                     "GROUP BY s.siteid, s.siteref, s.sitename, s.sitetype, s.sitestat, " +
                     "s.brgycode, s.brgyname, s.citycode, s.cityname " +
                     "HAVING COUNT(d.dispid) >= ? " +
                     "ORDER BY dispatch_count DESC, s.siteref ASC";

        try (Connection conn = dbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(startDate.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
            ps.setString(3, siteStatFilter);
            ps.setString(4, siteStatFilter);
            ps.setString(5, siteStatFilter);
            ps.setInt(6, minDispatches);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    report.add(new Report2Row(
                        rs.getString("siteref"),
                        rs.getString("sitename"),
                        rs.getString("sitetype"),
                        rs.getString("sitestat"),
                        rs.getString("brgycode"),
                        rs.getString("brgyname"),
                        rs.getString("citycode"),
                        rs.getString("cityname"),
                        rs.getInt("dispatch_count"),
                        rs.getTimestamp("earliest_created"),
                        rs.getTimestamp("latest_created")
                    ));
                }
            }
        }
        return report;
    }

    private Site mapRowToSite(ResultSet rs) throws SQLException {
        return new Site(
            rs.getInt("siteid"),
            rs.getString("siteref"),
            rs.getString("sitename"),
            rs.getString("sitetype"),
            rs.getString("brgycode"),
            rs.getString("brgyname"),
            rs.getString("citycode"),
            rs.getString("cityname"),
            rs.getString("address"),
            rs.getString("contact"),
            rs.getString("phone"),
            rs.getString("sitestat")
        );
    }
}