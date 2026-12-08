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
package uk.ac.leedsbeckett.bubblecarver.splitter;

import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.xml.stream.XMLEventReader;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import uk.ac.leedsbeckett.bubblecarver.combiner.Names;
import uk.ac.leedsbeckett.bubblecarver.data.GroupMap;
import uk.ac.leedsbeckett.bubblecarver.data.ResourceUsageSet;
import uk.ac.leedsbeckett.bubblecarver.stax.BetterIndentingXMLStreamWriter;
import uk.ac.leedsbeckett.bubblecarver.staxfilter.FullFilterContext;
import uk.ac.leedsbeckett.bubblecarver.staxfilter.ReaderNodeContext;
import uk.ac.leedsbeckett.bubblecarver.staxfilter.StaxFilterConfiguration;
import uk.ac.leedsbeckett.bubblecarver.staxfilter.WriterNodeContext;
import uk.ac.leedsbeckett.bubblecarver.util.FileUtilities;
import uk.ac.leedsbeckett.bubblecarver.util.PathResolver;

/**
 *
 * @author maber01
 */
public class BubbleSplitter
{
  final String courseFolderName;
  final Path sourcePath;
  final Path archivePath;
  final List<String> interestingStudentIds;
  final ResourceUsageSet resourceUsageSet;
  final GroupMap groupMap;
  final PathResolver pathResolver;

  final XMLOutputFactory writeFactory = XMLOutputFactory.newInstance();
  final XMLInputFactory readerFactory = XMLInputFactory.newInstance();

  public BubbleSplitter( 
          String courseFolderName,
          Path sourcePath, 
          Path archivePath, 
          PathResolver pathResolver, 
          List<String> interestingStudentIds,
          ResourceUsageSet resourceUsageSet,
          GroupMap groupMap )
  {
    this.courseFolderName = courseFolderName;
    this.sourcePath = sourcePath;
    this.archivePath = archivePath;
    this.pathResolver = pathResolver;
    this.interestingStudentIds = interestingStudentIds;
    this.resourceUsageSet = resourceUsageSet;
    this.groupMap = groupMap;
  }
  
  public void process() throws IOException, XMLStreamException
  {    
    for ( String sid : interestingStudentIds )
    {
      System.out.println( "Creating redacted archive file for student " + sid );
      //Path studentPath = this.studentBasePath.resolve( sid );
      Path studentPath = this.pathResolver.getStudentPath( sid, "blackboard", courseFolderName );
      Files.createDirectories( studentPath );
      Path tmpPath = studentPath.resolve( "redacted_archive_data_temporary.xml" );
      Path redactedPath = studentPath.resolve( "redacted_archive_data.xml" );
      try ( InputStream in = Files.newInputStream( sourcePath );
            FileWriter fileWriter = new FileWriter( tmpPath.toFile() );
              )
      {
        processOneStudent( sid, in, fileWriter, studentPath );
      }
      // This ensures that if we are overwriting an identical file
      // it will keep its timestamp and that will help avoid extra
      // work for git looking for changed files.
      FileUtilities.overwriteFileIfDifferent( tmpPath, redactedPath );
    }
  }
  
  void processOneStudent( String sid, InputStream in, FileWriter fileWriter, Path studentPath ) throws XMLStreamException, IOException
  {
    XMLEventReader reader = readerFactory.createXMLEventReader( in );
    XMLStreamWriter wrappedWriter = writeFactory.createXMLStreamWriter( fileWriter );
    BetterIndentingXMLStreamWriter writer = new BetterIndentingXMLStreamWriter( wrappedWriter );
    StaxFilterConfiguration config = new StaxFilterConfiguration();
    BubbleSplitterContext context = new BubbleSplitterContext( sid, archivePath, studentPath, groupMap, resourceUsageSet );
    config.outputFragment = true;
    FullFilterContext<BubbleSplitterContext,ReaderNodeContext,WriterNodeContext> ffc 
            = new FullFilterContext<>( context );
    
    SplitterFilter filter = new SplitterFilter( reader, writer, ffc, config );
    
    writer.writeStartDocument("UTF-8", "1.0");
    writer.writeCharacters( "\n" );
    filter.process();
    writer.writeEndDocument();
    writer.writeCharacters( "\n" );
  }
  
  
}
