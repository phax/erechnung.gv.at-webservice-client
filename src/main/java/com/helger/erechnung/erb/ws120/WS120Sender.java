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
package com.helger.erechnung.erb.ws120;

import java.net.MalformedURLException;
import java.net.URL;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.misc.ChangeNextMajorRelease;
import com.helger.base.exception.InitializationException;

/**
 * A wrapper for invoking the Webservice 1.2 for e-Rechnung.gv.at. The technical details can be
 * found at the link below.<br>
 * This sender authenticates with username and password (WS-Security) at txm.portal.at. This
 * authentication is no longer accepted from 2027-10-31 - use {@link WS120SenderMTls} for the
 * authentication via mTLS.
 *
 * @see "https://www.erb.gv.at/erb?p=info_channel_ws&tab=ws12"
 * @author Philip Helger
 */
@ChangeNextMajorRelease ("Remove - only mTLS is supported after 2027-10-31")
@NotThreadSafe
public class WS120Sender extends AbstractWS120Sender <WS120Sender>
{
  public static final URL ENDPOINT_URL_PRODUCTION;
  public static final URL ENDPOINT_URL_TEST;

  static
  {
    try
    {
      ENDPOINT_URL_PRODUCTION = new URL ("https://txm.portal.at/at.gv.bmf.erb/V1");
      ENDPOINT_URL_TEST = new URL ("https://txm.portal.at/at.gv.bmf.erb.test/V1");
    }
    catch (final MalformedURLException ex)
    {
      throw new InitializationException ("Failed to init URL", ex);
    }
  }

  public WS120Sender (@NonNull @Nonempty final String sWebserviceUsername,
                      @NonNull @Nonempty final String sWebservicePassword)
  {
    super (sWebserviceUsername, sWebservicePassword, ENDPOINT_URL_PRODUCTION);
  }

  // Overridden only to keep the binary compatible return type of previous versions
  @Override
  @NonNull
  public WS120Sender setURL (@NonNull final URL aURL)
  {
    return super.setURL (aURL);
  }
}
