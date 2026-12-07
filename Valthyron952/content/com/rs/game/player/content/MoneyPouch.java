package com.rs.game.player.content;

import java.io.Serializable;
import java.text.DecimalFormat;
import java.text.NumberFormat;

import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950Coins;
import com.rs.utils.Utils;

/**
 * The 910 engine's money pouch. COINS64: the total is a long bounded by {@link Native950Coins#MAX}
 * (2,147,483,649,147,483,647, the wiki's limit since the 12 June 2023 Max Cash Update); every amount a
 * caller adds or removes is still one int stack, and all arithmetic here is overflow-safe long arithmetic.
 */
public class MoneyPouch implements Serializable {

	private static final long serialVersionUID = -3847090682601697992L;

	private transient Player player;
	private boolean open;

	/**
	 * The floating +/- figure on the pouch icon: 950 script 5561(long amount, int direction 1 = '+' / 0 = '-', int 0).
	 * The 910 call sent (int, int), which the 950 script cannot read. Arguments go in 910 call order (reversed).
	 */
	private void figure(long amount, boolean added) {
		player.getPackets().sendRunScript(5561, 0, added ? 1 : 0, amount);
	}

	/** Coins the pouch can still take. */
	private long room() {
		return Native950Coins.room(getTotal());
	}

	public void addMoney(int amount, boolean delete) {
		if (!player.getControlerManager().processMoneyPouch())
			return;
		if (amount <= 0)
			return;
		if (room() <= 0)
			return; // a full pouch leaves the coins where they are (the historical int version returned here too)
		if (amount > room())
			amount = (int) room();
		if (amount > 1)
			player.sendMessage(Utils.getFormattedNumber(amount) + " coins have been added to your money pouch.", true);
		else
			player.sendMessage("One coin has been added to your money pouch.");
		figure(amount, true);
		setTotal(getTotal() + amount);
		if (delete)
			player.getInventory().deleteItem(new Item(995, amount));
		refresh();
	}

	public void addMoneyMisc(int amount) {
		if (amount <= 0)
			return;
		if (amount > room()) {
			player.sendMessage("Your money pouch is not big enough to hold that much cash.");
			if (player.getInventory().getAmountOf(995) != Integer.MAX_VALUE && (player.getInventory().containsItem(995, 1) || player.getInventory().hasFreeSlots())) {
				if ((long) player.getInventory().getAmountOf(995) + amount <= Integer.MAX_VALUE) {
					player.getInventory().addItem(new Item(995, amount));
					return;
				}
				final int addedAmount = Integer.MAX_VALUE - player.getInventory().getAmountOf(995);
				amount -= addedAmount;
				player.getInventory().addItem(new Item(995, addedAmount));
			}
			World.updateGroundItem(new Item(995, amount), player, player, 60, 0, false);
			return;
		}
		if (amount > 1) {
			player.sendMessage(Utils.getFormattedNumber(amount) + " coins have been added to your money pouch.", true);
		} else {
			player.sendMessage("One coin has been added to your money pouch.", true);
		}
		figure(amount, true);
		setTotal(getTotal() + amount);
		refresh();
	}

	public void addOverFlowMoney(int amount) {
		if (amount <= 0)
			return;
		if (amount > room()) {
			player.sendMessage("Your money pouch is not big enough to hold that much cash.");
			World.updateGroundItem(new Item(995, amount), player, player, 60, 0, false);
			return;
		}
		if (amount > 1) {
			player.sendMessage(Utils.getFormattedNumber(amount) + " coins have been added to your money pouch.", true);
		} else {
			player.sendMessage("One coin has been added to your money pouch.", true);
		}
		figure(amount, true);
		setTotal(getTotal() + amount);
		refresh();
	}

	private String getFormattedNumber(long amount) {
		return new DecimalFormat("#,###,##0").format(amount);
	}

	/** COINS64: a long, clamped into 0..Native950Coins.MAX. */
	public long getTotal() {
		return Native950Coins.clamp(player.getMoneyPouchValue());
	}

	/**
	 * COINS64: the pouch as ONE int amount (saturated at 2,147,483,647) for legacy callers that spend, offer or
	 * deposit a single int stack. Never use it for read-modify-write: {@code setTotal(getIntTotal() - x)} would
	 * destroy everything above the int range. Use {@link #getTotal()} for that.
	 */
	public int getIntTotal() {
		return (int) Math.min(Integer.MAX_VALUE, getTotal());
	}

	public void setTotal(long amount) {
		player.setMoneyPouchValue(Native950Coins.clamp(amount));
	}

	public void login() {
		if (open)
			player.getPackets().sendRunScript(5557, 1);
	}

	public void refresh() {
		long total = getTotal();
		// 950 script 5559 takes the pouch as a long (it also reads container 623's two stacks itself).
		player.getPackets().sendExecuteScript(5559, total);
		int[] stacks = Native950Coins.split(total);
		player.getPackets().sendItems(623, new Item[] { stacks[0] > 0 ? new Item(995, stacks[0]) : null,
				stacks[1] > 0 ? new Item(Native950Coins.BILLION_COIN, stacks[1]) : null });
	}

	public boolean removeMoneyMisc(int amount) {
		if (amount <= 0 || getTotal() == 0)
			return false;
		if (getTotal() < amount)
			amount = (int) getTotal();
		if (amount > 1)
			player.sendMessage(Utils.getFormattedNumber(amount) + " coins have been removed from your money pouch.", true);
		else
			player.sendMessage(Utils.getFormattedNumber(amount) + " coin has been removed from your money pouch.", true);
		setTotal(getTotal() - amount);
		figure(amount, false);
		refresh();
		return true;
	}

	public boolean removeAmount(int amount) {
		if (amount <= 0 || getTotal() == 0)
			return false;
		if (getTotal() < amount)
			return false;
		if (amount > 1)
			player.sendMessage(Utils.getFormattedNumber(amount) + " coins have been removed from your money pouch.", true);
		else
			player.sendMessage(Utils.getFormattedNumber(amount) + " coin has been removed from your money pouch.", true);
		setTotal(getTotal() - amount);
		figure(amount, false);
		refresh();
		return true;
	}

	public boolean takeMoneyFromPouch(int amount) {
		if (amount < 0)
			return false;
		if (getTotal() < amount)
			amount = (int) getTotal();
		if (amount == 0)
			return false;
		setTotal(getTotal() - amount);
		figure(amount, false);
		player.sendMessage((amount == 1 ? "One" : NumberFormat.getIntegerInstance().format(amount)) + " coin" + (amount == 1 ? "" : "s") + " " + (amount == 1 ? "has" : "have") + " been withdrawn from your money pouch.", true);
		refresh();
		return true;
	}

	public void sendExamine() {
		player.sendMessage("Your money pouch currently contains " + getFormattedNumber(getTotal()) + " coins.");
	}

	public void withdrawPouch(int amount) {
		if (player.getInventory().getNumberOf(995) == Integer.MAX_VALUE || amount <= 0 || getTotal() <= 0 || player.getInventory().getFreeSlots() == 0) {
			player.sendMessage("Inventory full. To make more room, sell, drop or bank something.");
			return;
		}
		if (player.getInventory().getNumberOf(995) > Integer.MAX_VALUE - amount)
			amount = Integer.MAX_VALUE - player.getInventory().getNumberOf(995);
		if (amount > getTotal())
			amount = (int) getTotal();
		if (amount > 1)
			player.sendMessage(Utils.getFormattedNumber(amount) + " coins have been removed from your money pouch.", true);
		else
			player.sendMessage("One coin has been removed from your money pouch.", true);
		setTotal(getTotal() - amount);
		player.getInventory().addItem(new Item(995, amount));
		figure(amount, false);
		refresh();
	}

	public boolean cantAdd() {
		return getTotal() >= Native950Coins.MAX;
	}

	public void setPlayer(Player player) {
		this.player = player;
	}

	public boolean isOpen() {
		return open;
	}

	public void setOpen(boolean open) {
		this.open = open;
	}

}
