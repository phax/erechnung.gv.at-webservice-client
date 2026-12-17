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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.junit.Ignore;
import org.junit.Test;
import org.w3c.dom.Node;

import com.helger.base.io.stream.StreamHelper;
import com.helger.config.ConfigFactory;
import com.helger.erechnung.erb.ws.MTlsClientCredentials;
import com.helger.io.resource.ClassPathResource;
import com.helger.io.resource.FileSystemResource;
import com.helger.xml.namespace.MapBasedNamespaceContext;
import com.helger.xml.serialize.read.DOMReader;

import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliveryEmbeddedAttachmentType;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliveryResponseType;
import at.gv.brz.eproc.erb.ws.invoicedelivery._201306.DeliverySettingsType;

/**
 * Unit test class for class {@link WS200SenderMTls}.
 *
 * @author Philip Helger
 */
public final class WS200SenderMTlsTest
{
  // See src/test/resources/application.properties
  private static final String USP_WS_P12_PATH = ConfigFactory.getDefaultConfig ().getAsString ("ws.p12.path");
  private static final String USP_WS_P12_PASSWORD = ConfigFactory.getDefaultConfig ().getAsString ("ws.p12.password");

  @NonNull
  private static MTlsClientCredentials _createCredentials () throws Exception
  {
    return MTlsClientCredentials.createFromPkcs12 (new FileSystemResource (USP_WS_P12_PATH),
                                                   USP_WS_P12_PASSWORD.toCharArray ());
  }

  @Test
  public void testDefaultURL () throws Exception
  {
    final MTlsClientCredentials aCredentials = MTlsClientCredentials.createFromPkcs12 (new ClassPathResource ("mtls/test-client.p12"),
                                                                                       "Test-Pw-123".toCharArray ());
    final WS200SenderMTls aSender = new WS200SenderMTls (aCredentials);
    assertEquals (WS200SenderMTls.ENDPOINT_URL_PRODUCTION, aSender.getURL ());
    aSender.setURL (WS200SenderMTls.ENDPOINT_URL_TEST);
    assertEquals (WS200SenderMTls.ENDPOINT_URL_TEST, aSender.getURL ());
  }

  /**
   * Basic test case. It is ignored by default, since no test client certificate is present. After
   * setting the properties in the "application.properties" file, this test can be "un-ignored".
   */
  @Test
  @Ignore
  public void testDeliverInvoiceViaDOMNode () throws Exception
  {
    final Node aXMLDocument = DOMReader.readXMLDOM (new ClassPathResource ("test-invoices/ebi60.xml"));
    assertNotNull ("Failed to read example invoice", aXMLDocument);

    final WS200SenderMTls aSender = new WS200SenderMTls (_createCredentials ());
    aSender.setDebugMode (true);

    // Send to test system?
    if (true)
      aSender.setURL (WS200SenderMTls.ENDPOINT_URL_TEST);

    final MapBasedNamespaceContext aNSCtx = new MapBasedNamespaceContext ();
    aNSCtx.addMapping ("eb", "http://www.ebinterface.at/schema/6p0/");
    aNSCtx.addMapping ("ds", "http://www.w3.org/2000/09/xmldsig#");
    aSender.setNamespaceContext (aNSCtx);

    // No attachments
    final List <DeliveryEmbeddedAttachmentType> aAttachments = null;

    final DeliverySettingsType aSettings = new DeliverySettingsType ();
    // Perform only technical validation
    aSettings.setTest (Boolean.TRUE);

    // Deliver it
    final DeliveryResponseType aResult = aSender.deliverInvoice (aXMLDocument, aAttachments, aSettings);
    assertNotNull (aResult.toString (), aResult.getSuccess ());
  }

  /**
   * Basic test case. It is ignored by default, since no test client certificate is present. After
   * setting the properties in the "application.properties" file, this test can be "un-ignored".
   */
  @Test
  @Ignore
  public void testDeliverInvoiceViaByteArray () throws Exception
  {
    final byte [] aXMLBytes = StreamHelper.getAllBytes (new ClassPathResource ("test-invoices/ebi60.xml"));
    assertNotNull ("Failed to read example invoice", aXMLBytes);

    final WS200SenderMTls aSender = new WS200SenderMTls (_createCredentials ());
    aSender.setDebugMode (true);

    // Send to test system
    if (true)
      aSender.setURL (WS200SenderMTls.ENDPOINT_URL_TEST);

    // No attachments
    final List <DeliveryEmbeddedAttachmentType> aAttachments = null;

    final DeliverySettingsType aSettings = new DeliverySettingsType ();
    // Perform only technical validation
    aSettings.setTest (Boolean.TRUE);

    // Deliver it
    final DeliveryResponseType aResult = aSender.deliverInvoice (aXMLBytes, aAttachments, aSettings);
    assertNotNull (aResult.toString (), aResult.getSuccess ());
  }
}
