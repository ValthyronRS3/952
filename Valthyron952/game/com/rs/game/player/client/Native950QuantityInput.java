package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.network.protocol.modern950.Native950Packets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.IntBinaryOperator;

/** One server-owned bank quantity request; the caller owns bank/dialogue lifecycle and mutation. */
public final class Native950QuantityInput {
    public enum Kind { WITHDRAW, DEPOSIT, DEFAULT, POUCH, POUCH_WITHDRAW }
    public static final int FRAME_HOST = 750, FRAME = 1418, INPUT_HOST = 2, INPUT = 1469;
    public static final int MODE = 17;
    private static volatile boolean verified;
    private final Thread owner = Thread.currentThread();
    private final Runnable verifier;
    private Pending pending;

    public Native950QuantityInput() { this(Native950QuantityInput::verify); }
    Native950QuantityInput(Runnable verifier) { this.verifier = Objects.requireNonNull(verifier, "verifier"); }

    /** Option 6 predicts quantity zero: its packet must still claim the original item. */
    public boolean beginWithdraw(long bankEpoch, int slot, int claimedItem, Native950Containers.Snapshot bank) {
        return begin(Kind.WITHDRAW,bankEpoch,slot,claimedItem,bank);
    }
    public boolean beginDeposit(long bankEpoch,int slot,int claimedItem,Native950Containers.Snapshot inventory) {
        return begin(Kind.DEPOSIT,bankEpoch,slot,claimedItem,inventory);
    }
    public boolean beginDefault(long bankEpoch,Native950Containers.Snapshot bank) {
        return begin(Kind.DEFAULT,bankEpoch,-1,-1,bank);
    }
    /**
     * Backpack "Add X to pouch". The state is the BACKPACK snapshot rather than the bank's, and
     * the stock arithmetic is WITHDRAW's - the clicked slot's stack, never a whole-container total.
     */
    public boolean beginPouch(long bankEpoch,int slot,int claimedItem,Native950Containers.Snapshot inventory) {
        return begin(Kind.POUCH,bankEpoch,slot,claimedItem,inventory);
    }
    /**
     * The pouch's own "Withdraw money pouch". Its stock is not a container slot at all: it is the
     * pouch total captured when the prompt opened, so {@code stock} is carried on the request and
     * the slot stays -1. The BACKPACK snapshot is still locked, so a backpack that changes while
     * the prompt is open cancels the reply exactly as every other kind does.
     */
    public boolean beginPouchWithdraw(long bankEpoch,long pouchTotal,Native950Containers.Snapshot inventory) {
        return pouchTotal>=1&&begin(Kind.POUCH_WITHDRAW,bankEpoch,-1,-1,inventory,pouchTotal);
    }
    private boolean begin(Kind kind,long bankEpoch,int slot,int claimedItem,Native950Containers.Snapshot state) {
        return begin(kind,bankEpoch,slot,claimedItem,state,0);
    }
    private boolean begin(Kind kind,long bankEpoch,int slot,int claimedItem,Native950Containers.Snapshot state,long stock) {
        checkOwner();
        if(pending!=null||state==null||state.ids.length!=state.amounts.length)return false;
        if(kind!=Kind.DEFAULT&&kind!=Kind.POUCH_WITHDRAW&&(slot<0||slot>=state.ids.length||claimedItem<0
                ||state.ids[slot]!=claimedItem||state.amounts[slot]<1))return false;
        verifier.run(); // A changed cache cannot acquire a request or display a prompt.
        pending=new Pending(kind,bankEpoch,slot,claimedItem,state,stock);
        return true;
    }
    public Kind kind(){checkOwner();return pending==null?null:pending.kind;}
    public boolean active() { checkOwner(); return pending != null; }
    public void cancel() { checkOwner(); pending = null; }

    /**
     * Retire ownership before validating the untrusted signed 64-bit reply. The
     * capacity callback receives (slot, stock-capped request) and must inspect
     * current destination capacity. DEFAULT is a preference and skips capacity.
     * There is no request ID on the wire: a reply cannot identify an older
     * prompt once another prompt is active. Never replace an active request.
     */
    public Accepted consume(long count, long bankEpoch, Native950Containers.Snapshot bank,
                            IntBinaryOperator capacity) {
        checkOwner();
        Pending request = pending;
        pending = null;
        // COINS64: the two pouch kinds take any positive i64 (typing more than there is means "all of it", and a pouch
        // can hold more than an int); the bank kinds keep their historical int ceiling.
        boolean pouch = request != null && (request.kind == Kind.POUCH || request.kind == Kind.POUCH_WITHDRAW);
        if (request == null || count < 1 || (!pouch && count > Integer.MAX_VALUE)
                || request.bankEpoch != bankEpoch || bank == null
                || !request.snapshot.same(bank)) return null;
        if(request.kind==Kind.DEFAULT)return new Accepted(request.kind,-1,-1,(int)count,(int)count);
        if(request.kind==Kind.POUCH_WITHDRAW) {
            long wanted=Math.min(count,request.stock);
            int taken=(int)Math.min(wanted,Objects.requireNonNull(capacity,"capacity").applyAsInt(-1,(int)Math.min(wanted,Integer.MAX_VALUE)));
            return taken<1?null:new Accepted(request.kind,-1,Native950MoneyPouch.COINS,taken,wanted);
        }
        long stock=request.amounts[request.slot];
        if(request.kind==Kind.DEPOSIT&&request.snapshot.ordinary(request.slot)) {
            stock=0;
            for(int slot=0;slot<request.ids.length;slot++)if(request.ids[slot]==request.itemId&&request.snapshot.ordinary(slot))
                stock=Math.min((long)Integer.MAX_VALUE,stock+request.amounts[slot]);
        }
        int requested=(int)Math.min(count,stock);
        int amount=Math.min(requested,Objects.requireNonNull(capacity,"capacity").applyAsInt(request.slot,requested));
        return amount<1?null:new Accepted(request.kind,request.slot,request.itemId,amount,requested);
    }

    /** Native input mode 17 emits the verified eight-byte COUNT_DIALOGUE packet. */
    public List<Native950Packets.Packet> promptPackets() {
        checkOwner();
        if (pending == null) throw new IllegalStateException("Quantity prompt requires an owned request");
        return Arrays.asList(
                Native950Packets.openSub(1477, FRAME_HOST, FRAME, true),
                Native950Packets.openSub(FRAME, INPUT_HOST, INPUT, true),
                Native950Packets.hideInterface(1477, 748, false),
                Native950Packets.runClientScript(17396, pending.kind==Kind.DEPOSIT ? "How many would you like to deposit?"
                        : pending.kind==Kind.DEFAULT ? "Set the default bank quantity:"
                        : pending.kind==Kind.POUCH ? "How many coins would you like to add?"
                        : pending.kind==Kind.POUCH_WITHDRAW ? "How many coins would you like to withdraw?"
                        : "How many would you like to withdraw?"));
    }

    /** Use after cancel or consume, while this adapter still owns the visible input frame. */
    public List<Native950Packets.Packet> cancelPackets() {
        checkOwner();
        return Arrays.asList(
                Native950Packets.runClientScript(1548, MODE),
                Native950Packets.closeSub(FRAME, INPUT_HOST),
                Native950Packets.closeSub(1477, FRAME_HOST),
                Native950Packets.hideInterface(1477, 748, true),
                Native950Packets.runClientScript(1364));
    }

    private void checkOwner() {
        if (Thread.currentThread() != owner) throw new IllegalStateException("Quantity request belongs to the world thread");
    }

    private static final class Pending {
        final Kind kind;
        final long bankEpoch;
        final int slot, itemId;
        /** POUCH_WITHDRAW only: the pouch total captured when the prompt opened (a long since COINS64). */
        final long stock;
        final int[] ids, amounts;
        final Native950Containers.Snapshot snapshot;
        Pending(Kind kind,long bankEpoch, int slot, int itemId, Native950Containers.Snapshot bank, long stock) {
            this.kind=kind; this.bankEpoch = bankEpoch; this.slot = slot; this.itemId = itemId; this.stock = stock;
            snapshot=bank.detachedCopy();ids = snapshot.ids; amounts = snapshot.amounts;
        }
    }

    public static final class Accepted {
        public final Kind kind;
        public final int slot, itemId, amount;
        /**
         * What the player asked for, capped only by the stock the prompt locked - never by the
         * destination's capacity. The difference between this and {@link #amount} is exactly the
         * part the destination could not take, which is what a "partial move" message reports.
         */
        public final long requested; // COINS64: a pouch withdrawal can ask for more than an int
        private Accepted(Kind kind,int slot, int itemId, int amount, long requested) {
            this.kind=kind; this.slot = slot; this.itemId = itemId; this.amount = amount; this.requested = requested;
        }
    }

    public static synchronized void verify() {
        if (verified) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Quantity input requires the paired flat cache");
        verifyFiles((index, group, file) -> Cache.STORE.getIndexes()[index].getFile(group, file));
        verified = true;
    }

    @FunctionalInterface interface CacheFiles { byte[] read(int index, int group, int file); }

    static void verifyFiles(CacheFiles files) {
        for (String entry : PINS) {
            String[] parts = entry.split(" ");
            String[] key = parts[0].split("/");
            byte[] data = files.read(Integer.parseInt(key[0]), Integer.parseInt(key[1]), Integer.parseInt(key[2]));
            if (data == null) throw new IllegalStateException("Missing quantity-input cache file " + parts[0]);
            try {
                byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
                StringBuilder actual = new StringBuilder();
                for (byte b : digest) actual.append(String.format("%02x", b & 255));
                // Routed through the shared gate rather than throwing directly, so this pin obeys
                // the same -Dvalthyron.native.verifyCache switch as every other one. A fail-closed
                // set with one member that ignores the switch is worse than none: the operator
                // turns it off, gets past four verifiers, and is stopped by the fifth for the same
                // underlying reason.
                NativeCacheVerification.requireBinding(
                        "Quantity-input", parts[0], parts[1], actual.toString());
            } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
        }
    }

    // Logical decompressed files, independently decoded in QUANTITY_INPUT.md and its verifier.
    private static final String[] PINS = {
        "3/1477/748 0e94e506e5f4dd60c2e118afa49553b46bbbb07ee7fb8a5c38b891ac2ad55774",
        "3/1477/750 e9a216adbc74197bff3f7c8cc89e842327671438baab5e51e757b1e86b2d0a5a",
        "3/1418/0 8442db47f15df87b08b8846ccf87762f3bafb1a23647b0b8fc9afb249816b3de",
        "3/1418/1 ad3df35bdbafc56d1becd2848fd2baac4e3feb433d4342e457c2754d9fe98d3a",
        "3/1418/2 4f08c684574cdba1b7033f6d1c64358e8c07a2cb86c67152c409b0bfeb76bcbd",
        "3/1418/3 189586b6f03df727cf66ef55c386519e87b2f7c51b5828b33b0fe82136b39357",
        "3/1418/4 8f8b9fdabc842d813cf3403aeb312a73f29e05faa11fb5b1d2fa9375e3cef16e",
        "3/1469/0 bd54df87065cb96d7412d337a6d16fc0805e7bf6ec5395af22376132d70646ff",
        "3/1469/1 ec3d85ed8dc97dfc7f6765700d7a5eda2931d0474d9b57c16370ce84b6ea8e1e",
        "3/1469/2 0032ffae022757dec82e6d8b875e58b8363368eff76904b1f6a96f4994b05634",
        "3/1469/3 bfe6333609c0e4d5f857b4cfff9ff53764a5de713071daf4bece0d98fcf46e91",
        "3/1469/4 675e9db10cb8fccdb24ec6b14248c4fbd5c3d78e81d20fac77812cadb357fee0",
        "3/1469/5 5a815fe09a146392ea55e666c7a8691f2521a65521b1efd702a3e027fa19c8da",
        "12/17396/0 d7bdd3cbfa358860961497d8712b4e825c943114e9ea948a687ab7f5a000ff96",
        "12/112/0 ae0802578ec2275c3db6a2ad9ec1fca9063999928339d722a8c1812aa0e394c0",
        "12/1564/0 100e717f152fd448269c873796bb77a34d7ac82cf0325c6495c4f0b5e03a841c",
        "12/1548/0 ca66c21ead8937eb1a431dce1db6431a35a7bae14f0e216b48517215d9205f4e",
        "12/1364/0 16d4b49e4b4a1b845b2999bbf8ba92d2356ec342a7cc7505c920925af71dccfb",
        "12/8536/0 76ec5668e5702345d9d977d063873f6d2dd32b5b6c0f20194096dcd8546f2d4e",
        "12/17393/0 60ec8d1999a9d10a755a684ae1c236fb419017db97c0a5e9dec3b10d55e6a5eb",
        "12/17398/0 9cff3fc6524f41a66e44530b7d990e55cb010501d37e2c5649d51e0c1b32142d",
        "12/1750/0 fa9f684db356b2028ec09b78561b071a0594e1e197e6d8662e7a8c3c15053128",
        "12/11726/0 b6b5759dd69e7e227041f1505cdfe4c3defb8ebb401355abd72951c3519a2d8d",
        "12/8421/0 538f76796f8ad460ef5dc918ed036c69fba0397def38049c87a96c43fb50bf3a",
        "12/13798/0 6c82ce1618e069e0e2a5e3946e867b7fee8f454119badcd275abed001aae60ed",
        "12/6793/0 e27c0ddee4502d816c836a1c47ac5aa5806cdd0a882958f84daf3baa0eeb4f6a",
        "12/6794/0 f940a8d5dd744eadbb6e5e1fc4fe710c38a6e8d9eb08d0f460fa23fe4af2cc17",
        "12/14234/0 f3aa003b8b4ce311ffe7c78ca6024f86ed150e812a6fc9d843ff486258fb05bd"
    };
}
