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

import java.net.URL;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Node;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.OverrideOnDemand;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.erechnung.erb.ws.AbstractWSSender;
import com.helger.wsclient.WSClientConfig;
import com.helger.wsclient.WSHelper;
import com.helger.xml.serialize.write.XMLWriter;
import com.helger.xml.serialize.write.XMLWriterSettings;

import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliverInvoiceFaultInvoice;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliveryEmbeddedAttachmentType;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliveryErrorDetailType;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliveryErrorType;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliveryInvoiceType;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliveryResponseType;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliverySettingsType;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliveryType;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.WSInvoiceDeliveryPort;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.WSInvoiceDeliveryService;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.WebServiceException;

/**
 * Abstract base class for invoking the Webservice 2.0 for e-Rechnung.gv.at, independent of the
 * authentication method. The technical details can be found at the link below.
 *
 * @see "https://www.erb.gv.at/erb?p=info_channel_ws&tab=ws20"
 * @author Philip Helger
 * @param <IMPLTYPE>
 *        The real implementation type
 * @since 5.1.0
 */
@NotThreadSafe
public abstract class AbstractWS200Sender <IMPLTYPE extends AbstractWS200Sender <IMPLTYPE>> extends
                                          AbstractWSSender <IMPLTYPE>
{
  // Logger to use
  private static final Logger LOGGER = LoggerFactory.getLogger (AbstractWS200Sender.class);

  private URL m_aURL;

  /**
   * Constructor for senders without username and password, e.g. for mTLS.
   *
   * @param aDefaultURL
   *        The default endpoint URL to use. May not be <code>null</code>.
   */
  protected AbstractWS200Sender (@NonNull final URL aDefaultURL)
  {
    m_aURL = ValueEnforcer.notNull (aDefaultURL, "DefaultURL");
  }

  /**
   * Constructor for senders with username and password.
   *
   * @param sWebserviceUsername
   *        USP Webservice username. May neither be <code>null</code> nor empty.
   * @param sWebservicePassword
   *        USP Webservice password. May neither be <code>null</code> nor empty.
   * @param aDefaultURL
   *        The default endpoint URL to use. May not be <code>null</code>.
   */
  protected AbstractWS200Sender (@NonNull @Nonempty final String sWebserviceUsername,
                                 @NonNull @Nonempty final String sWebservicePassword,
                                 @NonNull final URL aDefaultURL)
  {
    super (sWebserviceUsername, sWebservicePassword);
    m_aURL = ValueEnforcer.notNull (aDefaultURL, "DefaultURL");
  }

  /**
   * @return The endpoint URL to use. Never <code>null</code>.
   */
  @NonNull
  public final URL getURL ()
  {
    return m_aURL;
  }

  /**
   * Set the endpoint URL to use.
   *
   * @param aURL
   *        The endpoint URL. May not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public IMPLTYPE setURL (@NonNull final URL aURL)
  {
    ValueEnforcer.notNull (aURL, "URL");
    m_aURL = aURL;
    return thisAsT ();
  }

  @NonNull
  private static DeliveryResponseType _createError (@NonNull final String sField, @NonNull final String sMessage)
  {
    return _createError (sField, new CommonsArrayList <> (sMessage));
  }

  @NonNull
  private static DeliveryResponseType _createError (@NonNull final String sField,
                                                    @NonNull final List <String> aMessages)
  {
    final DeliveryResponseType ret = new DeliveryResponseType ();
    final DeliveryErrorType aError = new DeliveryErrorType ();
    for (final String sMessage : aMessages)
    {
      final DeliveryErrorDetailType aDetail = new DeliveryErrorDetailType ();
      aDetail.setField (sField);
      aDetail.setMessage (sMessage);
      aError.addErrorDetail (aDetail);
    }
    ret.setError (aError);
    return ret;
  }

  /**
   * Protected method to be overridden.
   *
   * @param aWSClientConfig
   *        Client config to be modified. May not be <code>null</code>.
   */
  @OverrideOnDemand
  protected void modifyWSClientConfig (@NonNull final WSClientConfig aWSClientConfig)
  {}

  /**
   * This is the main sending routine. It can be invoked multiple times with different invoices.
   *
   * @param aOriginalInvoice
   *        The original invoice in an XML representation. May not be <code>null</code>. It may be
   *        in any of the formats supported by ER&gt;B (ebInterface 4.x, 5.x or UBL 2.x).
   * @param aAttachments
   *        An optional list of attachments to this invoice. If the list is non- <code>null</code>
   *        it must contain only non-<code>null</code> elements.
   * @param aSettings
   *        The settings element as specified by the ER&gt;B Webservice 1.2. Within this settings
   *        element e.g. the test-flag can be set. May not be <code>null</code>.
   * @return A non-<code>null</code> upload status as returned by the ER&gt;B Webservice. In case of
   *         an internal error, a corresponding error structure is created.
   */
  @NonNull
  public DeliveryResponseType deliverInvoice (@NonNull final Node aOriginalInvoice,
                                              @Nullable final List <DeliveryEmbeddedAttachmentType> aAttachments,
                                              @NonNull final DeliverySettingsType aSettings)
  {
    ValueEnforcer.notNull (aOriginalInvoice, "OriginalInvoice");
    ValueEnforcer.notNull (aSettings, "Settings");

    // Convert XML node to a byte array
    final XMLWriterSettings aXWS = new XMLWriterSettings ().setCharset (getInvoiceEncoding ())
                                                           .setNamespaceContext (getNamespaceContext ());
    final byte [] aInvoiceBytes = XMLWriter.getNodeAsBytes (aOriginalInvoice, aXWS);
    if (aInvoiceBytes == null)
    {
      LOGGER.error ("Failed to serialize the specified XML document");
      return _createError ("document", "Failed to serialize the specified XML document");
    }

    if (false)
      LOGGER.info ("Created XML:\n" + new String (aInvoiceBytes, getInvoiceEncoding ()));

    return deliverInvoice (aInvoiceBytes, aAttachments, aSettings);
  }

  /**
   * This is the main sending routine. It can be invoked multiple times with different invoices.
   *
   * @param aInvoiceBytes
   *        The byte array representation of the XML invoice to be send. May not be
   *        <code>null</code>. It may be in any of the formats supported by ER&gt;B (ebInterface
   *        4.x, 5.x or UBL 2.x).
   * @param aAttachments
   *        An optional list of attachments to this invoice. If the list is non- <code>null</code>
   *        it must contain only non-<code>null</code> elements.
   * @param aSettings
   *        The settings element as specified by the ER&gt;B Webservice 1.2. Within this settings
   *        element e.g. the test-flag can be set. May not be <code>null</code>.
   * @return A non-<code>null</code> upload status as returned by the ER&gt;B Webservice. In case of
   *         an internal error, a corresponding error structure is created.
   */
  @NonNull
  public DeliveryResponseType deliverInvoice (@NonNull final byte [] aInvoiceBytes,
                                              @Nullable final List <DeliveryEmbeddedAttachmentType> aAttachments,
                                              @NonNull final DeliverySettingsType aSettings)
  {
    ValueEnforcer.notNull (aInvoiceBytes, "InvoiceBytes");
    ValueEnforcer.notNull (aSettings, "Settings");

    // Some debug output
    WSHelper.enableSoapLogging (isDebugMode ());

    // Prepare document
    final DeliveryType aDelivery = new DeliveryType ();

    // Main invoice
    final DeliveryInvoiceType aInvoice = new DeliveryInvoiceType ();
    aInvoice.setValue (aInvoiceBytes);
    aInvoice.setEncoding (getInvoiceEncoding ().name ());
    aDelivery.setInvoice (aInvoice);

    // Embedded attachments
    aDelivery.setEmbeddedAttachment (aAttachments);

    // ER>B does not support external attachments!

    // Settings
    aDelivery.setSettings (aSettings);

    try
    {
      final WSClientConfig aWSClientConfig = createWSClientConfig (m_aURL);

      // Customizing callback
      modifyWSClientConfig (aWSClientConfig);

      // Invoke WS
      final WSInvoiceDeliveryService aService = new WSInvoiceDeliveryService ();
      final WSInvoiceDeliveryPort aPort = aService.getWSInvoiceDeliveryPort ();
      aWSClientConfig.applyWSSettingsToBindingProvider ((BindingProvider) aPort);

      // Main sending
      final DeliveryResponseType aResult = aPort.deliverInvoice (aDelivery);
      return aResult;
    }
    catch (final DeliverInvoiceFaultInvoice ex)
    {
      LOGGER.error ("Error uploading the document to ER>B Webservice 2.0!", ex);
      return _createError ("document",
                           ex.getFaultInfo () != null ? ex.getFaultInfo ().getMessage ()
                                                      : new CommonsArrayList <> (ex.getMessage ()));
    }
    catch (final WebServiceException ex)
    {
      LOGGER.error ("Error transmitting the document to ER>B Webservice 2.0!", ex);
      return _createError ("webservice", ex.getMessage ());
    }
    catch (final Throwable t)
    {
      LOGGER.error ("Generic error invoking ER>B Webservice 2.0", t);
      return _createError ("general", t.getMessage ());
    }
  }
}
