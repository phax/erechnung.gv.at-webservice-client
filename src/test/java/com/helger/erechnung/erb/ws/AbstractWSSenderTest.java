/*
 * Copyright (C) 2014-2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.erechnung.erb.ws;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.helger.erechnung.erb.ws120.WS120Sender;
import com.helger.erechnung.erb.ws120.WS120SenderMTls;
import com.helger.erechnung.erb.ws200.WS200Sender;
import com.helger.erechnung.erb.ws200.WS200SenderMTls;
import com.helger.io.resource.ClassPathResource;
import com.helger.wsclient.WSClientConfig;

/**
 * Test class for class {@link AbstractWSSender} - mainly the authentication specific creation of
 * the {@link WSClientConfig}.
 *
 * @author Philip Helger
 */
public final class AbstractWSSenderTest
{
  private static MTlsClientCredentials _createCredentials () throws Exception
  {
    return MTlsClientCredentials.createFromPkcs12 (new ClassPathResource ("mtls/test-client.p12"),
                                                   "Test-Pw-123".toCharArray ());
  }

  @Test
  public void testUsernamePassword () throws Exception
  {
    final WS120Sender aSender120 = new WS120Sender ("user", "pw");
    assertEquals (WS120Sender.ENDPOINT_URL_PRODUCTION, aSender120.getURL ());
    WSClientConfig aCfg = aSender120.createWSClientConfig (aSender120.getURL ());
    assertEquals (1, aCfg.handlers ().size ());
    assertTrue (aCfg.handlers ().getFirstOrNull () instanceof SOAPAddWSSEHeaderHandler);
    assertNull (aCfg.getSSLSocketFactory ());

    final WS200Sender aSender200 = new WS200Sender ("user", "pw");
    assertEquals (WS200Sender.ENDPOINT_URL_PRODUCTION, aSender200.getURL ());
    aCfg = aSender200.createWSClientConfig (aSender200.getURL ());
    assertEquals (1, aCfg.handlers ().size ());
    assertTrue (aCfg.handlers ().getFirstOrNull () instanceof SOAPAddWSSEHeaderHandler);
  }

  @Test
  public void testMTls () throws Exception
  {
    final MTlsClientCredentials aCreds = _createCredentials ();
    for (final boolean bTrustAll : new boolean [] { false, true })
    {
      final WS120SenderMTls aSender120 = new WS120SenderMTls (aCreds).setTrustAllCertificates (bTrustAll);
      assertNull (aSender120.getWebserviceUsername ());
      WSClientConfig aCfg = aSender120.createWSClientConfig (aSender120.getURL ());
      // No WSSE header
      assertTrue (aCfg.handlers ().isEmpty ());
      assertNotNull (aCfg.getSSLSocketFactory ());

      final WS200SenderMTls aSender200 = new WS200SenderMTls (aCreds).setTrustAllCertificates (bTrustAll);
      aCfg = aSender200.createWSClientConfig (aSender200.getURL ());
      assertTrue (aCfg.handlers ().isEmpty ());
      assertNotNull (aCfg.getSSLSocketFactory ());
    }
  }
}
