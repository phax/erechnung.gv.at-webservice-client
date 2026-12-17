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

import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.Enumeration;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.http.security.TrustManagerTrustAll;
import com.helger.io.resource.IReadableResource;
import com.helger.security.keystore.EKeyStoreType;
import com.helger.security.keystore.KeyStoreHelper;

/**
 * The client credentials for the mutual TLS (mTLS) authentication against the ER&gt;B Webservices
 * hosted at <code>erw.ws.usp.gv.at</code>. The client certificate and its private key are generated
 * by the USP administrator of the company and downloaded as a PKCS#12 file, where the file and the
 * contained key are protected by the same password. Certificates are issued for at most 2 years.
 *
 * @author Philip Helger
 * @since 5.1.0
 */
@Immutable
public final class MTlsClientCredentials
{
  /**
   * The default duration before the expiry of the client certificate, in which a warning is logged.
   * USP itself highlights certificates that expire in less than 30 days.
   */
  public static final Duration DEFAULT_EXPIRY_WARNING_DURATION = Duration.ofDays (30);

  private static final Logger LOGGER = LoggerFactory.getLogger (MTlsClientCredentials.class);

  private final KeyStore m_aKeyStore;
  private final char [] m_aKeyPassword;
  private final String m_sAlias;
  private final X509Certificate m_aCertificate;

  private MTlsClientCredentials (@NonNull final KeyStore aKeyStore,
                                 final char @NonNull [] aKeyPassword,
                                 @NonNull @Nonempty final String sAlias,
                                 @NonNull final X509Certificate aCertificate)
  {
    m_aKeyStore = aKeyStore;
    m_aKeyPassword = aKeyPassword.clone ();
    m_sAlias = sAlias;
    m_aCertificate = aCertificate;
  }

  @NonNull
  @ReturnsMutableCopy
  private static ICommonsList <String> _getAllKeyAliases (@NonNull final KeyStore aKeyStore) throws GeneralSecurityException
  {
    final ICommonsList <String> ret = new CommonsArrayList <> ();
    final Enumeration <String> aAliases = aKeyStore.aliases ();
    while (aAliases.hasMoreElements ())
    {
      final String sAlias = aAliases.nextElement ();
      if (aKeyStore.isKeyEntry (sAlias))
        ret.add (sAlias);
    }
    return ret;
  }

  /**
   * @return The alias of the client key in the key store. Neither <code>null</code> nor empty.
   */
  @NonNull
  @Nonempty
  public String getAlias ()
  {
    return m_sAlias;
  }

  /**
   * @return The client certificate. Never <code>null</code>.
   */
  @NonNull
  public X509Certificate getCertificate ()
  {
    return m_aCertificate;
  }

  /**
   * @return The point in time after which the client certificate is no longer valid. Never
   *         <code>null</code>.
   */
  @NonNull
  public Instant getNotAfter ()
  {
    return m_aCertificate.getNotAfter ().toInstant ();
  }

  /**
   * @return <code>true</code> if the client certificate is already expired, <code>false</code> if
   *         not.
   */
  public boolean isExpired ()
  {
    return Instant.now ().isAfter (getNotAfter ());
  }

  /**
   * Check if the client certificate expires within the provided duration from now on. An already
   * expired certificate also matches.
   *
   * @param aDuration
   *        The duration to check. May not be <code>null</code>.
   * @return <code>true</code> if the client certificate expires within the provided duration,
   *         <code>false</code> if not.
   */
  public boolean isExpiringWithin (@NonNull final Duration aDuration)
  {
    ValueEnforcer.notNull (aDuration, "Duration");
    return Instant.now ().plus (aDuration).isAfter (getNotAfter ());
  }

  /**
   * Log an error if the client certificate is already expired, and a warning if it expires within
   * {@link #DEFAULT_EXPIRY_WARNING_DURATION}.
   */
  public void logExpiryWarnings ()
  {
    if (isExpired ())
      LOGGER.error ("The mTLS client certificate '" +
                    m_sAlias +
                    "' expired at " +
                    getNotAfter () +
                    ". Please generate a new certificate in USP.");
    else
      if (isExpiringWithin (DEFAULT_EXPIRY_WARNING_DURATION))
        LOGGER.warn ("The mTLS client certificate '" +
                     m_sAlias +
                     "' expires at " +
                     getNotAfter () +
                     ". Please generate a new certificate in USP in time.");
  }

  /**
   * Create a new {@link SSLContext} that uses the client key for authentication. TLS 1.3 is
   * preferred, TLS 1.2 is used as a fallback.
   *
   * @param bTrustAllCertificates
   *        <code>true</code> to not verify the server certificate at all (insecure), or
   *        <code>false</code> to use the default trust store of the JDK.
   * @return A new and initialised {@link SSLContext}. Never <code>null</code>.
   * @throws GeneralSecurityException
   *         On error initialising the context
   */
  @NonNull
  public SSLContext createSSLContext (final boolean bTrustAllCertificates) throws GeneralSecurityException
  {
    final KeyManagerFactory aKMF = KeyManagerFactory.getInstance (KeyManagerFactory.getDefaultAlgorithm ());
    aKMF.init (m_aKeyStore, m_aKeyPassword);

    // null means: use the default trust store
    final TrustManager [] aTrustManagers = bTrustAllCertificates ? new TrustManager [] { new TrustManagerTrustAll () }
                                                                 : null;

    final SSLContext aSSLContext = SSLContext.getInstance ("TLS");
    aSSLContext.init (aKMF.getKeyManagers (), aTrustManagers, null);
    return aSSLContext;
  }

  /**
   * Create a new {@link SSLSocketFactory} that uses the client key for authentication.
   *
   * @param bTrustAllCertificates
   *        <code>true</code> to not verify the server certificate at all (insecure), or
   *        <code>false</code> to use the default trust store of the JDK.
   * @return A new {@link SSLSocketFactory}. Never <code>null</code>.
   * @throws GeneralSecurityException
   *         On error initialising the underlying context
   * @see #createSSLContext(boolean)
   */
  @NonNull
  public SSLSocketFactory createSSLSocketFactory (final boolean bTrustAllCertificates) throws GeneralSecurityException
  {
    return createSSLContext (bTrustAllCertificates).getSocketFactory ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (this).append ("Alias", m_sAlias)
                                       .appendPassword ("KeyPassword")
                                       .append ("Subject", m_aCertificate.getSubjectX500Principal ().getName ())
                                       .append ("NotAfter", getNotAfter ())
                                       .getToString ();
  }

  /**
   * Create client credentials from an already loaded key store.
   *
   * @param aKeyStore
   *        The key store containing the client key. May not be <code>null</code>.
   * @param aKeyPassword
   *        The password of the client key. May not be <code>null</code>.
   * @param sAlias
   *        The alias of the client key to use. May be <code>null</code> if the key store contains
   *        exactly one key entry.
   * @return The new credentials. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the key store contains no or more than one key and no alias is provided, if the
   *         alias does not denote a private key, or if no X.509 certificate is present.
   * @throws GeneralSecurityException
   *         If the key cannot be read, e.g. because of a wrong password
   * @throws IOException
   *         Never expected, as the key store is only created in memory
   */
  @NonNull
  public static MTlsClientCredentials createFromKeyStore (@NonNull final KeyStore aKeyStore,
                                                          final char @NonNull [] aKeyPassword,
                                                          @Nullable final String sAlias) throws GeneralSecurityException, IOException
  {
    ValueEnforcer.notNull (aKeyStore, "KeyStore");
    ValueEnforcer.notNull (aKeyPassword, "KeyPassword");

    final String sRealAlias;
    if (sAlias == null)
    {
      final ICommonsList <String> aKeyAliases = _getAllKeyAliases (aKeyStore);
      if (aKeyAliases.size () != 1)
        throw new IllegalArgumentException ("The key store must contain exactly one key entry, if no alias is provided, but it contains " +
                                            aKeyAliases.size () +
                                            ": " +
                                            aKeyAliases);
      sRealAlias = aKeyAliases.getFirstOrNull ();
    }
    else
    {
      if (!aKeyStore.isKeyEntry (sAlias))
        throw new IllegalArgumentException ("The key store contains no key entry with alias '" + sAlias + "'");
      sRealAlias = sAlias;
    }

    // Throws an exception if the password is wrong
    final KeyStore.Entry aEntry = aKeyStore.getEntry (sRealAlias, new KeyStore.PasswordProtection (aKeyPassword));
    if (!(aEntry instanceof final KeyStore.PrivateKeyEntry aPrivateKeyEntry))
      throw new IllegalArgumentException ("The key store entry with alias '" + sRealAlias + "' is not a private key");

    final Certificate aCert = aPrivateKeyEntry.getCertificate ();
    if (!(aCert instanceof final X509Certificate aX509Cert))
      throw new IllegalArgumentException ("The key store entry with alias '" +
                                          sRealAlias +
                                          "' contains no X.509 certificate");

    // Ensure the key manager can only choose this key
    final KeyStore aSingleKeyStore = KeyStoreHelper.createKeyStoreWithOnlyOneItem (aKeyStore, sRealAlias, aKeyPassword);
    return new MTlsClientCredentials (aSingleKeyStore, aKeyPassword, sRealAlias, aX509Cert);
  }

  /**
   * Create client credentials from a PKCS#12 file as downloaded from USP. The file must contain
   * exactly one key entry, and the file and the key must be protected by the same password.
   *
   * @param aResource
   *        The resource containing the PKCS#12 file. May not be <code>null</code>.
   * @param aPassword
   *        The password of the PKCS#12 file and the key. May not be <code>null</code>.
   * @return The new credentials. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the resource cannot be opened or if the file does not contain exactly one key
   * @throws GeneralSecurityException
   *         If the key cannot be read
   * @throws IOException
   *         If the file cannot be read, e.g. because of a wrong password
   */
  @NonNull
  public static MTlsClientCredentials createFromPkcs12 (@NonNull final IReadableResource aResource,
                                                        final char @NonNull [] aPassword) throws GeneralSecurityException, IOException
  {
    ValueEnforcer.notNull (aResource, "Resource");
    ValueEnforcer.notNull (aPassword, "Password");

    final KeyStore aKeyStore = EKeyStoreType.PKCS12.getKeyStore ();
    try (final InputStream aIS = aResource.getInputStream ())
    {
      if (aIS == null)
        throw new IllegalArgumentException ("Failed to open PKCS#12 file " + aResource.getPath ());
      aKeyStore.load (aIS, aPassword);
    }
    return createFromKeyStore (aKeyStore, aPassword, null);
  }
}
