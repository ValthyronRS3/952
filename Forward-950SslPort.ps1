# The native client sends the cache handshake to the jav_config secure port, 443.
# This listens on the two world addresses and forwards each to that world's game port.
# Live defaults: world 2 (Leagues) is 31.214.141.202, world 1 is 87.237.52.10.
# Development passes 127.0.0.1 and 127.0.0.2 so this process never binds the live addresses.
param(
 [string]$World1Host = '87.237.52.10',
 [string]$World2Host = '31.214.141.202',
 [string]$RecordName = 'ssl-forward.pid.json'
)
$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath($PSScriptRoot)
$log = Join-Path $root 'logs'
New-Item -ItemType Directory -Path $log -Force | Out-Null
$recordPath = Join-Path $log $RecordName
[pscustomobject]@{
  ProcessId = $PID
  Workspace = $root
  CreatedUtc = [DateTime]::UtcNow.ToString('o')
} | ConvertTo-Json | Set-Content -LiteralPath $recordPath -Encoding UTF8

Add-Type -TypeDefinition @'
using System;
using System.Net;
using System.Net.Sockets;
using System.Threading;
public static class Forward950SslPort {
  public static void Run(string world1Host, string world2Host) {
    var world1 = new Thread(() => Listen(world1Host));
    world1.IsBackground = true;
    world1.Start();
    if (!string.IsNullOrEmpty(world2Host) && !world2Host.Equals("none", StringComparison.OrdinalIgnoreCase)) {
      var leagues = new Thread(() => Listen(world2Host));
      leagues.IsBackground = true;
      leagues.Start();
    }
    world1.Join();
  }

  static void Listen(string address) {
    var listener = new TcpListener(IPAddress.Parse(address), 443);
    listener.Start();
    while (true) {
      var incoming = listener.AcceptTcpClient();
      var target = address;
      ThreadPool.QueueUserWorkItem(_ => Bridge(incoming, target));
    }
  }

  static void Bridge(TcpClient incoming, string address) {
    TcpClient upstream = null;
    try {
      incoming.NoDelay = true;
      upstream = new TcpClient();
      upstream.NoDelay = true;
      upstream.Connect(IPAddress.Parse(address), 43650);
      var left = incoming.GetStream();
      var right = upstream.GetStream();
      var toUpstream = new Thread(() => Pump(left, right));
      var toClient = new Thread(() => Pump(right, left));
      toUpstream.IsBackground = true;
      toClient.IsBackground = true;
      toUpstream.Start();
      toClient.Start();
      toUpstream.Join();
      toClient.Join();
    } catch {
    } finally {
      try { incoming.Close(); } catch {}
      if (upstream != null) try { upstream.Close(); } catch {}
    }
  }

  static void Pump(System.IO.Stream from, System.IO.Stream to) {
    var buffer = new byte[16384];
    try {
      int read;
      while ((read = from.Read(buffer, 0, buffer.Length)) > 0) {
        to.Write(buffer, 0, read);
        to.Flush();
      }
    } catch {
    }
    try { to.Close(); } catch {}
  }
}
'@
[Forward950SslPort]::Run($World1Host, $World2Host)
