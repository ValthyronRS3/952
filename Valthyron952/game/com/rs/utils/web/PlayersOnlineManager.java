package com.rs.utils.web;

import com.rs.Settings;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Updates Players online on the website.
 *
 * @author Noel
 */
public class PlayersOnlineManager {

    public static boolean ENABLED = true;
	
    private static void setWebsitePlayersOnline(int amount) throws IOException {
        //Auto-catch to debug on test server.
        if(amount < 10)
            return;
        String key = Settings.DEBUG ? "xl2jbn1b61" : "xzda2Xkw3key";
        System.setProperty("http.agent", "Chrome");
        URL url = new URL("http://valthyron-ps.com/playercount.php?key="+key+"&amount=" + amount);
        HttpURLConnection httpConn = (HttpURLConnection) url.openConnection();
        httpConn.addRequestProperty("User-Agent", "Mozilla/4.76");
        int responseCode = httpConn.getResponseCode();

        if (responseCode == HttpURLConnection.HTTP_OK) {
            httpConn.getInputStream().close();
        }
    }

	
	/**
	 * Updates the players online.
	 */
	public static void updatePlayersOnline() {
		if (!ENABLED)
			return;

		/*try {
			setWebsitePlayersOnline(World.getPlayersOnline());
		} catch (Exception e) {
			System.err.println("Error updating players online - website.");
			ENABLED = false;
		}*/
	}

}
