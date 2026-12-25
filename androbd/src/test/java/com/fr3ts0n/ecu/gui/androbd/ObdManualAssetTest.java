package com.fr3ts0n.ecu.gui.androbd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;

public class ObdManualAssetTest
{
    @Test
    public void embeddedManualPdfExistsAndHasValidHeader() throws Exception
    {
        File assetFile = new File("src/main/assets/" + ObdManualActivity.PDF_ASSET_NAME);
        assertTrue("Expected embedded PDF asset at " + assetFile.getAbsolutePath(), assetFile.exists());
        assertEquals(408956L, assetFile.length());

        byte[] header = new byte[5];
        try (FileInputStream in = new FileInputStream(assetFile))
        {
            assertEquals(5, in.read(header));
        }
        assertEquals("%PDF-", new String(header, StandardCharsets.US_ASCII));
    }
}
