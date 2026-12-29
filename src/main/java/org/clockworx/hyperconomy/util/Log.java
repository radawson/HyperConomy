package org.clockworx.hyperconomy.util;

import regalowl.simpledatalib.CommonFunctions;
import org.clockworx.hyperconomy.HyperConomy;



public class Log {
	
	private transient HyperConomy hc;
	
	public Log(HyperConomy hc) {
		this.hc = hc;
	}
	
	public void writeSQLLog(String playername, String action, String object, Double amount, Double money, Double tax, String store, String type) {
		String statement = "Insert Into " + TableNames.table("log") + " (TIME, CUSTOMER, ACTION, OBJECT, AMOUNT, MONEY, TAX, STORE, TYPE)"
		            + " Values (NOW(),'" + playername + "','" + action + "','" + object + "','" + amount + "','" + CommonFunctions.twoDecimals(money) + "','" + CommonFunctions.twoDecimals(tax) + "','" + store + 
		        "','" + type + "')";
		hc.getSQLWrite().addToQueue(statement);
	}
	
	public void writeAuditLog(String account, String action, Double amount, String economy) {
		String statement = "Insert Into " + TableNames.table("audit_log") + " (TIME, ACCOUNT, ACTION, AMOUNT, ECONOMY) Values (NOW(),'" + account + "','" + action + "','" + amount + "','" + economy + "')";
		hc.getSQLWrite().addToQueue(statement);
	}


  	
}
