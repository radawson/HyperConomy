package org.clockworx.hyperconomy.account;

import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import regalowl.simpledatalib.sql.QueryResult;
import org.clockworx.hyperconomy.HyperConomy;
import org.clockworx.hyperconomy.event.DataLoadEvent;
import org.clockworx.hyperconomy.event.HyperEvent;
import org.clockworx.hyperconomy.event.DataLoadEvent.DataLoadType;
import org.clockworx.hyperconomy.event.HyperEventListener;
import org.clockworx.hyperconomy.event.minecraft.HPlayerJoinEvent;
import org.clockworx.hyperconomy.event.minecraft.HPlayerQuitEvent;
import org.clockworx.hyperconomy.minecraft.HLocation;
import regalowl.simpledatalib.file.FileConfiguration;
import org.clockworx.hyperconomy.util.LoadGuard;
import org.clockworx.hyperconomy.util.TableNames;

public class HyperPlayerManager implements HyperEventListener {

	private transient HyperConomy hc;
	private transient FileConfiguration config;
	private boolean playersLoaded;
	private boolean playerValidationScheduled;
	private boolean loggedMissingOverride;
	private String defaultServerShopAccount;
	private boolean uuidSupport;
	private ConcurrentHashMap<String, HyperPlayer> hyperPlayers = new ConcurrentHashMap<String, HyperPlayer>();
	private ConcurrentHashMap<String, String> uuidIndex = new ConcurrentHashMap<String, String>();
	
	public HyperPlayerManager(HyperConomy hc) {
		this.hc = hc;
		playersLoaded = false;
		config = hc.getConf();
		defaultServerShopAccount = config.getString("shop.default-server-shop-account");
		uuidSupport = config.getBoolean("enable-feature.uuid-support");
		hc.getHyperEventHandler().registerListener(this);
	}
	
	
	@Override
	public void handleHyperEvent(HyperEvent event) {
		if (event instanceof DataLoadEvent) {
			DataLoadEvent devent = (DataLoadEvent)event;
			if (devent.loadType == DataLoadType.ECONOMY) {
				new Thread(new Runnable() {
					public void run() {
						LoadGuard.runThenAdvance(hc, "load players", new Runnable() {
							public void run() {
								loadData();
							}
						}, new Runnable() {
							public void run() {
								// loadData schedules the PLAYER event after the main-thread
								// validation pass. If that async query never starts the
								// pass, fire PLAYER here so loading cannot stall.
								if (!playersLoaded && !playerValidationScheduled) {
									firePlayersLoaded();
								}
							}
						});
					}
				}).start();
			} else if (devent.loadType == DataLoadType.BANK) {
				Runnable loadDefaultAccount = new Runnable() {
					public void run() {
						LoadGuard.runThenAdvance(hc, "load default account", new Runnable() {
							public void run() {
								if (defaultServerShopAccount != null
										&& !hc.getDataManager().accountExists(defaultServerShopAccount)) {
									HyperPlayer defaultAccount = new HyperPlayer(hc, defaultServerShopAccount);
									if (defaultAccount.getEconomy() != null) {
										hyperPlayers.put(defaultServerShopAccount.toLowerCase(), defaultAccount);
										defaultAccount.setBalance(hc.getConf().getDouble("shop.default-server-shop-account-initial-balance"));
										defaultAccount.setUUID(UUID.randomUUID().toString());
									}
								}
							}
						}, new Runnable() {
							public void run() {
								hc.getHyperEventHandler().fireEventFromAsyncThread(new DataLoadEvent(DataLoadType.DEFAULT_ACCOUNT));
								hc.getDebugMode().ayncDebugConsoleMessage("Default account loaded.");
							}
						});
					}
				};
				try {
					hc.getMC().runTask(loadDefaultAccount);
				} catch (Throwable scheduleError) {
					LoadGuard.log(hc, "schedule default account", scheduleError);
					if (hc.enabled()) {
						loadDefaultAccount.run();
					}
				}
			}
		} else if (event instanceof HPlayerJoinEvent) {
			HPlayerJoinEvent hevent = (HPlayerJoinEvent)event;
			try {
				HyperPlayer hp = hevent.getHyperPlayer();
				hp.validate();
				if (hc.getCurrencyManager() != null) {
					hc.getCurrencyManager().settlePendingItemBalance(hp);
				}
				if (hc.getLocationEconomyManager() != null) {
					hc.getLocationEconomyManager().apply(hp);
				}
				if (hp.getName().equalsIgnoreCase(config.getString("shop.default-server-shop-account"))) hc.getMC().kickPlayer(hevent.getHyperPlayer(), hc.getLanguageFile().get("CANT_USE_ACCOUNT"));
			} catch (Exception e) {
				hc.gSDL().getErrorWriter().writeError(e);
			}
		} else if (event instanceof HPlayerQuitEvent) {
			HPlayerQuitEvent hevent = (HPlayerQuitEvent)event;
			try {
				if (hc.getHyperLock().loadLock()) {return;}
				HLocation l = hevent.getHyperPlayer().getLocation();
				String name = hevent.getHyperPlayer().getName();
				if (hyperPlayers.containsKey(name.toLowerCase())) {
					HyperPlayer hp = hyperPlayers.get(name.toLowerCase());
					if (hp == null) {return;}
					hp.setLocation(l);
				}
			} catch (Exception e) {
				hc.gSDL().getErrorWriter().writeError(e);
			}
		}
	}
	

	private void loadData() {
		hyperPlayers.clear();
		uuidIndex.clear();
		playerValidationScheduled = false;
		QueryResult playerData = hc.getSQLRead().select("SELECT * FROM " + TableNames.table("players"));
		while (playerData.next()) {
			try {
				HLocation sl = new HLocation(playerData.getString("WORLD"), playerData.getDouble("X"), playerData.getDouble("Y"), playerData.getDouble("Z"));
				String override = "";
				try {
					override = playerData.getString("ECONOMY_OVERRIDE");
				} catch (Exception missingOverride) {
					if (!loggedMissingOverride) {
						loggedMissingOverride = true;
						LoadGuard.log(hc, "read player ECONOMY_OVERRIDE", missingOverride);
					}
					override = "";
				}
				HyperPlayer hplayer = new HyperPlayer(hc, playerData.getString("NAME"), playerData.getString("UUID"), playerData.getString("ECONOMY"), 
						playerData.getDouble("BALANCE"), sl, playerData.getString("HASH"), playerData.getString("SALT"), override);
				if (hplayer.getName() == null) {
					continue;
				}
				hyperPlayers.put(hplayer.getName().toLowerCase(), hplayer);
				if (hplayer.getUUIDString() != null && hplayer.getName() != null) {
					uuidIndex.put(hplayer.getUUIDString(), hplayer.getName().toLowerCase());
				}
			} catch (Throwable rowError) {
				LoadGuard.log(hc, "load player row", rowError);
			}
		}
		playerData.close();
		Runnable validatePlayers = new Runnable() {
			public void run() {
				LoadGuard.runThenAdvance(hc, "validate players", new Runnable() {
					public void run() {
						for (HyperPlayer hp:hyperPlayers.values()) {
							try {
								hp.validate();
							} catch (Throwable validateError) {
								LoadGuard.log(hc, "validate player " + (hp == null ? "null" : hp.getName()), validateError);
							}
						}
						for (String p : hc.getMC().getOnlinePlayerNames()) {
							try {
								if (p == null) {
									continue;
								}
								HyperPlayer hp = null;
								if (!hyperPlayers.containsKey(p.toLowerCase())) {
									if (hc.getMC().isNpc(p)) {
										continue;
									}
									hp = new HyperPlayer(hc, p);
									if (hp.getEconomy() == null) {
										continue;
									}
									hyperPlayers.put(p.toLowerCase(), hp);
									if (hp.getUUIDString() != null) uuidIndex.put(hp.getUUIDString(), p.toLowerCase());
								} else {
									hp = hyperPlayers.get(p.toLowerCase());
								}
								if (hp != null && p.equalsIgnoreCase(config.getString("shop.default-server-shop-account"))) {
									hp.kickPlayer(hc.getLanguageFile().get("CANT_USE_ACCOUNT"));
								}
							} catch (Throwable onlineError) {
								LoadGuard.log(hc, "load online player " + p, onlineError);
							}
						}
					}
				}, new Runnable() {
					public void run() {
						firePlayersLoaded();
					}
				});
			}
		};
		try {
			playerValidationScheduled = true;
			hc.getMC().runTask(validatePlayers);
		} catch (Throwable scheduleError) {
			playerValidationScheduled = false;
			LoadGuard.log(hc, "schedule player validation", scheduleError);
			if (hc.enabled()) {
				validatePlayers.run();
			}
		}
	}

	/**
	 * Marks players loaded and advances the startup chain to {@code PLAYER}.
	 */
	private void firePlayersLoaded() {
		if (playersLoaded) {
			return;
		}
		playersLoaded = true;
		hc.getHyperEventHandler().fireEventFromAsyncThread(new DataLoadEvent(DataLoadType.PLAYER));
		hc.getDebugMode().ayncDebugConsoleMessage("Players loaded.");
	}
	
	

	public ArrayList<HyperPlayer> getOnlinePlayers() {
		return hc.getMC().getOnlinePlayers();
	}


	public boolean uuidSupport() {
		return uuidSupport;
	}


	
	
	public HyperAccount getDefaultServerShopAccount() {
		return hc.getDataManager().getAccount(defaultServerShopAccount);
	}
	

	
	public boolean hyperPlayerExists(String name) {
		if (name == null || name == "") {return false;}
		return hyperPlayers.containsKey(name.toLowerCase());
	}
	public boolean hyperPlayerExistsWithUUID(UUID uuid) {
		if (uuid == null) {return false;}
		return uuidIndex.containsKey(uuid.toString());
	}
	
	/**
	 * @param player
	 * @return The HyperPlayer with the specified name.  If the HyperPlayer doesn't exist it will be created.  This method should only return null if the given name is null.
	 * Existing stored accounts are returned even when the name currently belongs to an NPC,
	 * so leftover rows remain readable. New NPC accounts are not created.
	 */
	public HyperPlayer getHyperPlayer(String player) {
		if (player == null || player.equals("")) {return null;}
		String playerName = player.toLowerCase();
		if (hyperPlayers.containsKey(playerName) && hyperPlayers.get(playerName) != null) {
			return hyperPlayers.get(playerName);
		} else {
			return addPlayer(player);
		}
	}
	public HyperPlayer getHyperPlayer(UUID uuid) {
		if (uuid == null) {return null;}
		if (uuidIndex.containsKey(uuid.toString())) {
			String pName = uuidIndex.get(uuid.toString());
			return hyperPlayers.get(pName.toLowerCase());
		}
		return null;
	}
	
	public ArrayList<HyperPlayer> getHyperPlayers() {
		ArrayList<HyperPlayer> hps = new ArrayList<HyperPlayer>();
		for (HyperPlayer hp:hyperPlayers.values()) {
			hps.add(hp);
		}
		return hps;
	}
	public ArrayList<String> getHyperPlayerNames() {
		ArrayList<String> names = new ArrayList<String>();
		for (String player:hyperPlayers.keySet()) {
			names.add(player);
		}
		return names;
	}
	
	public void removeHyperPlayer(HyperPlayer hp) {
		if (hp == null) return;
		if (hp.getName() != null) hyperPlayers.remove(hp.getName().toLowerCase());
		if (hp.getUUIDString() != null) uuidIndex.remove(hp.getUUIDString());
	}
	public void addHyperPlayer(HyperPlayer hp) {
		hyperPlayers.put(hp.getName().toLowerCase(), hp);
		if (hp.getUUIDString() != null) uuidIndex.put(hp.getUUIDString(), hp.getName().toLowerCase());
	}
	
	 

	public HyperPlayer addPlayer(String player) {
		if (player == null || player.equalsIgnoreCase("")) return null;
		if (!playersLoaded) {
			String trace = "";
			for (StackTraceElement e:Thread.currentThread().getStackTrace()) {
				trace += e.getMethodName() + ", ";
			}
			hc.getDebugMode().ayncDebugConsoleMessage("addPlayer() called before players loaded for: " + player + "; trace: " + trace);
			return null;
		}
		String playerName = player.toLowerCase();
		if (!hyperPlayers.containsKey(playerName)) {
			if (isNpcIdentity(player, null)) return null;
			//dm.getHyperBankManager().renameBanksWithThisName(playerName);
			HyperPlayer newHp = new HyperPlayer(hc, player);
			if (newHp.getEconomy() == null) {
				return null;
			}
			hyperPlayers.put(playerName, newHp);
			if (newHp.getUUIDString() != null) uuidIndex.put(newHp.getUUIDString(), playerName);
			return newHp;
		} else {
			HyperPlayer hp = hyperPlayers.get(playerName);
			if (hp != null) {
				return hp;
			} else {
				if (isNpcIdentity(player, null)) return null;
				HyperPlayer newHp = new HyperPlayer(hc, player);
				if (newHp.getEconomy() == null) {
					return null;
				}
				hyperPlayers.put(playerName, newHp);
				if (newHp.getUUIDString() != null) uuidIndex.put(newHp.getUUIDString(), playerName);
				return newHp;
			}
		}
	}
	
	public int purgeDeadAccounts() {
		int purgeCount = 0;
		for (HyperPlayer hp:getHyperPlayers()) {
			if (hp.safeToDelete()) {
				hp.delete();
				purgeCount++;
			}
		}
		return purgeCount;
	}

	/**
	 * NPCs must never receive HyperConomy player accounts or economies.
	 *
	 * @param name player or NPC name
	 * @param uuid player or NPC UUID
	 * @return {@code true} when this identity is an NPC
	 */
	private boolean isNpcIdentity(String name, UUID uuid) {
		if (hc == null || hc.getMC() == null) {
			return false;
		}
		if (name != null && hc.getMC().isNpc(name)) {
			return true;
		}
		return uuid != null && hc.getMC().isNpc(uuid);
	}
	
	
}
