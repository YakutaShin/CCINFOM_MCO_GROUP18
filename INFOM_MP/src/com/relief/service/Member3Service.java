package com.relief.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.List;

import com.relief.model.Report3Row;
import com.relief.util.DatabaseUtil;

public class Member3Service {
	public List<Report3Row> getReport(String startDate, String endDate) throws SQLException {

	    List<Report3Row> results = new ArrayList<>();

	    // Database query and result processing go here
	    String sql = """
	    		
SELECT    i.itemcode, i.itemname, i.unit,
          d.disptype, 
          COUNT(*)                   AS ReleasedLineCount,
          COUNT(DISTINCT dl.disp_no) AS DispatchCount,
          COUNT(DISTINCT r.lot_no)   AS LotCount,
          SUM(dl.relqty)             AS TotalReleasedQuantity
FROM      items i       JOIN receipts r
						  ON i.itemcode = r.itemcode
						JOIN dispatchlines dl
						  ON r.lot_no = dl.lot_no
					    JOIN dispatches d
						  ON dl.disp_no = d.disp_no
WHERE     d.`release` IS NOT NULL
AND       dl.relqty > 0
AND d.`release` >= ?
AND d.`release` < DATE_ADD(?, INTERVAL 1 DAY)
GROUP BY  i.itemcode, i.itemname, i.unit, d.disptype
HAVING    SUM(dl.relqty) >= 0
ORDER BY  TotalReleasedQuantity DESC, i.itemname, d.disptype;

	    
""";

try (Connection conn = new DatabaseUtil().getConnection();
     PreparedStatement stmt = conn.prepareStatement(sql);
     ResultSet rs = stmt.executeQuery()) {

while (rs.next()) {

    Report3Row row = new Report3Row(
        rs.getString("itemcode"),
        rs.getString("itemname"),
        rs.getString("unit"),
        rs.getLong("ReleasedLineCount"),
        rs.getString("disptype"),
        rs.getLong("DispatchCount"),
        rs.getLong("LotCount"),
        rs.getLong("TotalReleasedQuantity")
    );

    results.add(row);
}

		return results;
	}

}
	
}