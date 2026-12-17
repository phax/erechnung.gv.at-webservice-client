Liebes e-Rechnung.gv.at-Team,

vielen Dank für die frühzeitige Information und die ausführliche Dokumentation zur Umstellung auf mTLS! Bei der Vorbereitung der Anpassungen sind ein paar Fragen aufgetaucht, die vermutlich auch für andere Softwarehersteller interessant sind. Ich würde mich sehr freuen, wenn Sie bei Gelegenheit kurz darauf eingehen könnten:

1. **WS-Security-Header:** Sollen beim Aufruf der neuen Endpunkte unter erw.ws.usp.gv.at überhaupt keine WS-Security-Header (UsernameToken mit Benutzername und Passwort) mehr mitgeschickt werden? Und falls ein Client sie doch noch mitschickt: Werden sie ignoriert oder führt das zu einem Fehler?

2. **Testmöglichkeit:** Ab wann können Softwarehersteller gegen die neuen Test-Endpunkte (at.gv.bmf.erb.test/...) testen? Ist es schon vor Juni 2027 möglich, ein Client-Zertifikat für ein Test-Webservicekonto zu erzeugen?

3. **Zertifikate für Test und Produktion:** Gilt ein im USP erzeugtes Client-Zertifikat für die Test- und die Produktionsumgebung gleichermaßen, oder braucht man getrennte Zertifikate?

4. **Zertifikatswechsel:** Können für ein Webservicekonto mehrere Zertifikate gleichzeitig gültig sein, sodass ein neues Zertifikat schon vor Ablauf des alten eingespielt werden kann, ohne dass es eine Unterbrechung gibt?

5. **Schnittstelle selbst:** Bleiben die WSDLs und die Nachrichten der Webservices 1.2 und 2.0 unverändert, sodass sich nur die URL und die Authentifizierung ändern? Ist die WSDL unter der neuen URL abrufbar (z. B. mit "?wsdl")?

6. **Bisherige Test-URL:** In der Ankündigung steht als bisherige Test-URL https://txm.portal.at/at.gv.bmf.test/V1 bzw. /V2. Viele Clients nutzen bisher https://txm.portal.at/at.gv.bmf.erb.test/V1 bzw. /V2. Ist das nur ein Tippfehler in der Ankündigung, oder gibt es tatsächlich beide Adressen?

7. **Parallelbetrieb:** Ist es richtig, dass bis zum 31.10.2027 beide Wege parallel funktionieren (alte URL mit Benutzername/Passwort, neue URL mit mTLS), und dass mit dem Stichtag 30.6.2027 nur der späteste Termin für die Umstellung gemeint ist?

Vielen Dank schon im Voraus für Ihre Unterstützung und beste Grüße
Philip Helger
