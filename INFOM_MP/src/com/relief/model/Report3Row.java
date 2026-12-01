package com.relief.model;

public class Report3Row {

	private String itemCode;
	private String itemName;
	private String unit;
	private long releasedLineCount;
	
	private String dispatchMethod;
	private long dispatchCount;
	
	private long lotCount;
	
	private long totalReleasedQuantity;
	
	public String getItemCode() {
		return itemCode;
	}

	public String getItemName() {
		return itemName;
	}


	public String getUnit() {
		return unit;
	}

	public long getReleasedLineCount() {
		return releasedLineCount;
	}

	public String getDispatchMethod() {
		return dispatchMethod;
	}

	public long getDispatchCount() {
		return dispatchCount;
	}

	public long getLotCount() {
		return lotCount;
	}

	public long getTotalReleasedQuantity() {
		return totalReleasedQuantity;
	}

	public Report3Row(String itemCode, String itemName, String unit, long releasedLineCount, String dispatchMethod,
			long dispatchCount, long lotCount, long totalReleasedQuantity) {
		super();
		this.itemCode = itemCode;
		this.itemName = itemName;
		this.unit = unit;
		this.releasedLineCount = releasedLineCount;
		this.dispatchMethod = dispatchMethod;
		this.dispatchCount = dispatchCount;
		this.lotCount = lotCount;
		this.totalReleasedQuantity = totalReleasedQuantity;
	}

	
	
	
	
}
