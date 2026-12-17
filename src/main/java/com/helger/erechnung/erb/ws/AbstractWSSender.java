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

import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import javax.xml.namespace.NamespaceContext;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.misc.ChangeNextMajorRelease;
import com.helger.annotation.style.OverrideOnDemand;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.base.trait.IGenericImplTrait;
import com.helger.wsclient.WSClientConfig;

/**
 * Abstract base class for for the e-Rechnung.gv.at Webservice wrapper.<br>
 * Senders using username and password (WS-Security) pass the credentials to the constructor,
 * senders using mTLS use the constructor without arguments and overwrite
 * {@link #applyAuthentication(WSClientConfig)}.
 *
 * @author Philip Helger
 * @param <IMPLTYPE>
 *        The real implementation type
 */
@NotThreadSafe
public abstract class AbstractWSSender <IMPLTYPE extends AbstractWSSender <IMPLTYPE>> implements
                                       IGenericImplTrait <IMPLTYPE>
{
  // Default encoding according to XSD
  public static final Charset DEFAULT_INVOICE_ENCODING = StandardCharsets.UTF_8;
  public static final boolean DEFAULT_DEBUG = false;
  public static final boolean DEFAULT_TRUST_ALL_CERTIFICATES = false;
  public static final boolean DEFAULT_TRUST_ALL_HOSTNAMES = false;

  @ChangeNextMajorRelease ("Remove username and password - only mTLS is supported after 2027-10-31")
  private final String m_sWebserviceUsername;
  private final String m_sWebservicePassword;
  private Charset m_aInvoiceEncoding = DEFAULT_INVOICE_ENCODING;
  private boolean m_bDebugMode = DEFAULT_DEBUG;
  private boolean m_bTrustAllCertificates = DEFAULT_TRUST_ALL_CERTIFICATES;
  private boolean m_bTrustAllHostnames = DEFAULT_TRUST_ALL_HOSTNAMES;
  private NamespaceContext m_aNSCtx;

  /**
   * Constructor for senders that do not use username and password, e.g. because they authenticate
   * via mTLS.
   *
   * @since 5.1.0
   */
  protected AbstractWSSender ()
  {
    m_sWebserviceUsername = null;
    m_sWebservicePassword = null;
  }

  /**
   * Constructor for senders that authenticate with username and password via WS-Security.
   *
   * @param sWebserviceUsername
   *        USP Webservice username. May neither be <code>null</code> nor empty.
   * @param sWebservicePassword
   *        USP Webservice password. May neither be <code>null</code> nor empty.
   */
  public AbstractWSSender (@NonNull @Nonempty final String sWebserviceUsername,
                           @NonNull @Nonempty final String sWebservicePassword)
  {
    m_sWebserviceUsername = ValueEnforcer.notEmpty (sWebserviceUsername, "Webservice Username");
    m_sWebservicePassword = ValueEnforcer.notEmpty (sWebservicePassword, "Webservice Password");
  }

  /**
   * @return The web service user name as specified in the constructor. Only <code>null</code> if
   *         the sender does not use username and password (e.g. for mTLS).
   */
  @Nullable
  public final String getWebserviceUsername ()
  {
    return m_sWebserviceUsername;
  }

  /**
   * @return The web service password as specified in the constructor. Only <code>null</code> if the
   *         sender does not use username and password (e.g. for mTLS).
   */
  @Nullable
  public final String getWebservicePassword ()
  {
    return m_sWebservicePassword;
  }

  /**
   * @return The encoding of the XML invoice to be used. The default value is
   *         {@link #DEFAULT_INVOICE_ENCODING}.
   */
  @NonNull
  public final Charset getInvoiceEncoding ()
  {
    return m_aInvoiceEncoding;
  }

  /**
   * Set the encoding of the original XML invoice to be used. The default value is
   * {@link #DEFAULT_INVOICE_ENCODING}.
   *
   * @param aInvoiceEncoding
   *        The new encoding to be used. May not be <code>null</code>.
   * @return this
   */
  @NonNull
  public final IMPLTYPE setInvoiceEncoding (@NonNull final Charset aInvoiceEncoding)
  {
    ValueEnforcer.notNull (aInvoiceEncoding, "InvoiceEncoding");
    m_aInvoiceEncoding = aInvoiceEncoding;
    return thisAsT ();
  }

  /**
   * @return <code>true</code> if the debug mode is enabled, <code>false</code> if not. The default
   *         value is {@link #DEFAULT_DEBUG}.
   */
  public final boolean isDebugMode ()
  {
    return m_bDebugMode;
  }

  /**
   * Change the setting of the debug mode. Enabling the debug mode means, that the exchanged
   * Webservice messages are logged to stdout.
   *
   * @param bDebugMode
   *        The new value of the debug flag. <code>true</code> to enable debug mode,
   *        <code>false</code> to disable it.
   * @return this
   */
  @NonNull
  public final IMPLTYPE setDebugMode (final boolean bDebugMode)
  {
    m_bDebugMode = bDebugMode;
    return thisAsT ();
  }

  /**
   * @return <code>true</code> if the Webservice connection trusts all certificates and therefore
   *         does not check for certificate revocation etc. If this is enabled, the security of
   *         transmission cannot be guaranteed! The default value is
   *         {@link #DEFAULT_TRUST_ALL_CERTIFICATES}.
   */
  public final boolean isTrustAllCertificates ()
  {
    return m_bTrustAllCertificates;
  }

  /**
   * Change whether the the Webservice connection trusts all certificates and therefore does not
   * check for certificate revocation etc. If this is enabled, the security of transmission cannot
   * be guaranteed! The default value is {@link #DEFAULT_TRUST_ALL_CERTIFICATES}.<br>
   * Internally a special {@link javax.net.ssl.SSLContext} with a
   * com.helger.commons.ws.TrustManagerTrustAll is created.
   *
   * @param bTrustAllCertificates
   *        <code>true</code> to lower the security level and disable the certificate check, or
   *        <code>false</code> to enable the certificate check.
   * @return this
   */
  @NonNull
  public final IMPLTYPE setTrustAllCertificates (final boolean bTrustAllCertificates)
  {
    m_bTrustAllCertificates = bTrustAllCertificates;
    return thisAsT ();
  }

  /**
   * @return <code>true</code> if the Webservice connection does not check the hostname as specified
   *         in the certificate of the receiver. For ER&gt;B this should always be
   *         <code>false</code>. If this is enabled, the security of transmission cannot be
   *         guaranteed! The default value is {@link #DEFAULT_TRUST_ALL_HOSTNAMES}. For ER&gt;B the
   *         hostname check should always be enabled.
   */
  public final boolean isTrustAllHostnames ()
  {
    return m_bTrustAllHostnames;
  }

  /**
   * Change whether the the Webservice connection should check the hostname as specified in the
   * certificate of the receiver or not. If this is enabled, the security of transmission cannot be
   * guaranteed! The default value is {@link #DEFAULT_TRUST_ALL_HOSTNAMES}. For ER&gt;B the hostname
   * check should always be enabled.<br>
   * Internally a special com.helger.commons.ws.HostnameVerifierVerifyAll is installed.
   *
   * @param bTrustAllHostnames
   *        <code>true</code> to lower the security level and trust all hostnames, or
   *        <code>false</code> to enable the certificate hostname check.
   * @return this
   */
  @NonNull
  public final IMPLTYPE setTrustAllHostnames (final boolean bTrustAllHostnames)
  {
    m_bTrustAllHostnames = bTrustAllHostnames;
    return thisAsT ();
  }

  /**
   * @return The namespace context (the mapping from XML prefix to namespace URL). May be
   *         <code>null</code>.
   */
  @Nullable
  public final NamespaceContext getNamespaceContext ()
  {
    return m_aNSCtx;
  }

  /**
   * Set the namespace context to be used. This is only used, if a conversion from DOMNode to a byte
   * array is performed.
   *
   * @param aNSCtx
   *        The namespace context to be used. May be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public final IMPLTYPE setNamespaceContext (@Nullable final NamespaceContext aNSCtx)
  {
    m_aNSCtx = aNSCtx;
    return thisAsT ();
  }

  /**
   * Apply the authentication to the provided client configuration. This is called after the
   * certificate and hostname settings were applied. The default implementation adds the WS-Security
   * username and password header, if a username and password were provided in the constructor.
   *
   * @param aWSClientConfig
   *        The client configuration to modify. Never <code>null</code>.
   * @throws GeneralSecurityException
   *         In case of a security error
   * @since 5.1.0
   */
  @OverrideOnDemand
  protected void applyAuthentication (@NonNull final WSClientConfig aWSClientConfig) throws GeneralSecurityException
  {
    if (m_sWebserviceUsername != null && m_sWebservicePassword != null)
    {
      // Ensure the WSSE headers are added using our handler
      aWSClientConfig.handlers ().add (new SOAPAddWSSEHeaderHandler (m_sWebserviceUsername, m_sWebservicePassword));
    }
  }

  /**
   * Create the Webservice client configuration for the provided endpoint URL, considering the
   * settings of this sender and the authentication.
   *
   * @param aURL
   *        The endpoint URL to use. May not be <code>null</code>.
   * @return The new client configuration. Never <code>null</code>.
   * @throws GeneralSecurityException
   *         In case of a security error
   * @since 5.1.0
   */
  @NonNull
  protected final WSClientConfig createWSClientConfig (@NonNull final URL aURL) throws GeneralSecurityException
  {
    ValueEnforcer.notNull (aURL, "URL");

    final WSClientConfig aWSClientConfig = new WSClientConfig (aURL);

    if (m_bTrustAllCertificates)
    {
      // Should not be necessary for ER>B, as the server certificates chain to public root
      // certificates
      aWSClientConfig.setSSLSocketFactoryTrustAll ();
    }

    if (m_bTrustAllHostnames)
      aWSClientConfig.setHostnameVerifierTrustAll ();

    applyAuthentication (aWSClientConfig);
    return aWSClientConfig;
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (this).append ("webserviceUsername", m_sWebserviceUsername)
                                       .appendPassword ("webservicePassword")
                                       .append ("invoiceEncoding", m_aInvoiceEncoding)
                                       .append ("debugMode", m_bDebugMode)
                                       .append ("trustAllCertificates", m_bTrustAllCertificates)
                                       .append ("trustAllHostnames", m_bTrustAllHostnames)
                                       .append ("NSCtx", m_aNSCtx)
                                       .getToString ();
  }
}
