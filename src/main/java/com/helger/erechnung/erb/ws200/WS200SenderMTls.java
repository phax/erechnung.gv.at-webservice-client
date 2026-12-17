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
package com.helger.erechnung.erb.ws200;

import java.net.MalformedURLException;
import java.net.URL;
import java.security.GeneralSecurityException;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.exception.InitializationException;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.erechnung.erb.ws.MTlsClientCredentials;
import com.helger.wsclient.WSClientConfig;

/**
 * A wrapper for invoking the Webservice 2.0 for e-Rechnung.gv.at using mutual TLS (mTLS) with a
 * client certificate for authentication. No WS-Security username and password header is sent.
 *
 * @see "https://www.erb.gv.at/erb?p=info_channel_ws&tab=ws20"
 * @author Philip Helger
 * @since 5.1.0
 */
@NotThreadSafe
public class WS200SenderMTls extends AbstractWS200Sender <WS200SenderMTls>
{
  public static final URL ENDPOINT_URL_PRODUCTION;
  public static final URL ENDPOINT_URL_TEST;

  static
  {
    try
    {
      ENDPOINT_URL_PRODUCTION = new URL ("https://erw.ws.usp.gv.at/at.gv.bmf.erb/wsinvoicedelivery200");
      ENDPOINT_URL_TEST = new URL ("https://erw.ws.usp.gv.at/at.gv.bmf.erb.test/wsinvoicedelivery200");
    }
    catch (final MalformedURLException ex)
    {
      throw new InitializationException ("Failed to init URL", ex);
    }
  }

  private final MTlsClientCredentials m_aClientCredentials;

  /**
   * Constructor. The production endpoint is used by default.
   *
   * @param aClientCredentials
   *        The client certificate and key to authenticate with. May not be <code>null</code>.
   */
  public WS200SenderMTls (@NonNull final MTlsClientCredentials aClientCredentials)
  {
    super (ENDPOINT_URL_PRODUCTION);
    m_aClientCredentials = ValueEnforcer.notNull (aClientCredentials, "ClientCredentials");
  }

  /**
   * @return The client credentials as provided in the constructor. Never <code>null</code>.
   */
  @NonNull
  public final MTlsClientCredentials getClientCredentials ()
  {
    return m_aClientCredentials;
  }

  @Override
  protected void applyAuthentication (@NonNull final WSClientConfig aWSClientConfig) throws GeneralSecurityException
  {
    m_aClientCredentials.logExpiryWarnings ();

    // The client key is part of the SSL socket factory - no WSSE header
    aWSClientConfig.setSSLSocketFactory (m_aClientCredentials.createSSLSocketFactory (isTrustAllCertificates ()));
  }

  @Override
  public String toString ()
  {
    return ToStringGenerator.getDerived (super.toString ())
                            .append ("ClientCredentials", m_aClientCredentials)
                            .getToString ();
  }
}
