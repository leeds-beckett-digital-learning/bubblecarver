/*
 * Copyright 2026 maber01.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package uk.ac.leedsbeckett.bubblecarver.reporter;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Set;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.apache.commons.io.file.SimplePathVisitor;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;
import uk.ac.leedsbeckett.bubblecarver.util.FileUtilities;
import uk.ac.leedsbeckett.bubblecarver.util.PathResolver;
import uk.ac.leedsbeckett.bubblecarver.xsl.GeneralListHelper;

/**
 *
 * @author maber01
 */
public class BubbleReporter
{
  private static DocumentBuilder builder;
  private final Transformer transformStudentReport;
  private final String style;

  public BubbleReporter( Transformer transformStudentReport, String style )
  {
    this.transformStudentReport       = transformStudentReport;
    this.style                        = style;
  }
  
  public void processStudent( Path datafilepath ) throws IOException, TransformerException, ParserConfigurationException, SAXException
  {
    if ( builder == null )
    {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setNamespaceAware( true );
      builder = factory.newDocumentBuilder();
    }
    
    Path reporttemp = datafilepath.getParent().resolve( PathResolver.REPORTTEMPFILENAME );
    Path report = datafilepath.getParent().resolve( PathResolver.REPORTFILENAME );
    GeneralListHelper listHelper = new GeneralListHelper();
    
    // Same source document is used multiple times so good idea to load
    // whole thing into memory as DOM document.
    Document doc = builder.parse( datafilepath.toFile() );
    //doc.getDocumentElement().normalize();
    
    try ( OutputStream out = Files.newOutputStream( reporttemp ) )
    {
      DOMSource source = new DOMSource( doc );
      StreamResult result = new StreamResult( out );
      transformStudentReport.reset();
      transformStudentReport.clearParameters();
      transformStudentReport.setParameter( "style", style );
      transformStudentReport.setParameter( "list-helper-id", listHelper.getId() );
      transformStudentReport.transform( source, result );
    }
    FileUtilities.overwriteFileIfDifferent( reporttemp, report );
    
    
    for ( String outcomeDefId : listHelper.getList() )
    {
      System.out.println( "Gradebook line ID: " + outcomeDefId );
      Path columnreporttemp = datafilepath.getParent().resolve( 
              PathResolver.REPORTOUTDEFPREFIX + outcomeDefId + PathResolver.REPORTTEMPOUTDEFSUFFIX );
      Path columnreport = datafilepath.getParent().resolve( 
              PathResolver.REPORTOUTDEFPREFIX + outcomeDefId + PathResolver.REPORTOUTDEFSUFFIX );
      try ( OutputStream out = Files.newOutputStream( columnreporttemp ) )
      {
        DOMSource source = new DOMSource( doc );
        StreamResult result = new StreamResult( out );
        transformStudentReport.reset();
        transformStudentReport.clearParameters();
        transformStudentReport.setParameter( "style", style );
        transformStudentReport.setParameter( "outcome-def-id", outcomeDefId );
        transformStudentReport.transform( source, result );
      }
      FileUtilities.overwriteFileIfDifferent( columnreporttemp, columnreport );
    }
    
    // Delete column reports from previous run that aren't wanted anymore
    // Look at all files in the directory to find them...
    Files.walkFileTree( datafilepath.getParent(), Set.of(), 1, 
            new SimplePathVisitor()
            {
              @Override
              public FileVisitResult visitFile( Path source, BasicFileAttributes sourceattrs ) throws IOException
              {
                // File name to string
                String sSource = source.getFileName().toString();
                // Do nothing if name is wrong pattern for a column report
                if ( PathResolver.REPORTFILENAME.equals( sSource ) )
                  return FileVisitResult.CONTINUE;
                if ( !sSource.startsWith( PathResolver.REPORTOUTDEFPREFIX ) || !sSource.endsWith( PathResolver.REPORTOUTDEFSUFFIX ) )
                  return FileVisitResult.CONTINUE;
                // Looks like a column report so parse out the outcomedefinition ID
                int a = PathResolver.REPORTOUTDEFPREFIX.length();
                int b = sSource.length() - PathResolver.REPORTOUTDEFSUFFIX.length();
                String outcomeDefId = sSource.substring( a, b );
                // Now delete the file if the outcomedef was missing 
                // from the report we just generated. Looking in
                // hashmap would be faster than list but probably not
                // significant in the grand scheme of things
                if ( !listHelper.getList().contains( outcomeDefId ) )
                  Files.deleteIfExists( source );
                return FileVisitResult.CONTINUE;
              }              
            }            
        );
    
    
    listHelper.release();

    // Just in case this saved some memory on last use.
    transformStudentReport.reset();
  }
}
