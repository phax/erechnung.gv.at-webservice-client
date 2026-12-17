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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.security.KeyStore;
import java.time.Duration;
import java.time.Instant;

import javax.net.ssl.SSLContext;

import org.junit.Test;

import com.helger.io.resource.ClassPathResource;
import com.helger.security.keystore.EKeyStoreType;
import com.helger.security.keystore.KeyStoreHelper;

/**
 * Test class for class {@link MTlsClientCredentials}.
 *
 * @author Philip Helger
 */
public final class MTlsClientCredentialsTest
{
  private static final String PASSWORD = "Test-Pw-123";

  @Test
  public void testCreateFromPkcs12 () throws Exception
  {
    final MTlsClientCredentials aCreds = MTlsClientCredentials.createFromPkcs12 (new ClassPathResource ("mtls/test-client.p12"),
                                                                                 PASSWORD.toCharArray ());
    assertEquals ("test-client", aCreds.getAlias ());
    assertNotNull (aCreds.getCertificate ());
    assertTrue (aCreds.getCertificate ()
                      .getSubjectX500Principal ()
                      .getName ()
                      .contains ("erechnung-webservice-client test"));

    // The test certificate is valid for 100 years
    assertTrue (aCreds.getNotAfter ().isAfter (Instant.now ().plus (Duration.ofDays (365))));
    assertFalse (aCreds.isExpired ());
    assertFalse (aCreds.isExpiringWithin (MTlsClientCredentials.DEFAULT_EXPIRY_WARNING_DURATION));
    assertTrue (aCreds.isExpiringWithin (Duration.ofDays (365 * 200)));

    // No exception expected
    aCreds.logExpiryWarnings ();

    // The password must not be part of the string representation
    assertFalse (aCreds.toString ().contains (PASSWORD));
  }

  @Test
  public void testCreateSSLContext () throws Exception
  {
    final MTlsClientCredentials aCreds = MTlsClientCredentials.createFromPkcs12 (new ClassPathResource ("mtls/test-client.p12"),
                                                                                 PASSWORD.toCharArray ());
    for (final boolean bTrustAll : new boolean [] { false, true })
    {
      final SSLContext aCtx = aCreds.createSSLContext (bTrustAll);
      assertNotNull (aCtx);
      assertEquals ("TLS", aCtx.getProtocol ());
      assertNotNull (aCreds.createSSLSocketFactory (bTrustAll));
    }
  }

  @Test
  public void testWrongPassword () throws Exception
  {
    try
    {
      MTlsClientCredentials.createFromPkcs12 (new ClassPathResource ("mtls/test-client.p12"), "wrong".toCharArray ());
      fail ();
    }
    catch (final IOException ex)
    {
      // expected - PKCS#12 integrity check fails
    }
  }

  @Test
  public void testNonExistingFile () throws Exception
  {
    try
    {
      MTlsClientCredentials.createFromPkcs12 (new ClassPathResource ("mtls/does-not-exist.p12"),
                                              PASSWORD.toCharArray ());
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }
  }

  @Test
  public void testMultipleKeys () throws Exception
  {
    // Without alias it is ambiguous
    try
    {
      MTlsClientCredentials.createFromPkcs12 (new ClassPathResource ("mtls/two-keys.p12"), PASSWORD.toCharArray ());
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }

    final KeyStore aKS = KeyStoreHelper.loadKeyStoreDirect (EKeyStoreType.PKCS12,
                                                            "mtls/two-keys.p12",
                                                            PASSWORD.toCharArray ());

    // Explicit alias
    final MTlsClientCredentials aCreds = MTlsClientCredentials.createFromKeyStore (aKS,
                                                                                   PASSWORD.toCharArray (),
                                                                                   "key2");
    assertEquals ("key2", aCreds.getAlias ());
    assertTrue (aCreds.getCertificate ().getSubjectX500Principal ().getName ().contains ("CN=key2"));
    assertNotNull (aCreds.createSSLContext (false));

    // Unknown alias
    try
    {
      MTlsClientCredentials.createFromKeyStore (aKS, PASSWORD.toCharArray (), "key3");
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }
  }
}
