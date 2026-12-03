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
package uk.ac.leedsbeckett.bubblecarver.combiner;

import javax.xml.stream.XMLEventReader;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import uk.ac.leedsbeckett.bubblecarver.staxfilter.*;

/**
 *
 * @author maber01
 */
public class UsersFilter extends CombinerFilter
{
  
  FilterMatcherImpl[] matchers = 
  {
    // Omit all descendent nodes of a node that has switched into OMIT mode
    new FilterMatcherImpl( Mode.OMIT,                      new ProcessOmitted() ),
    
    // Make record of ID
    new FilterMatcherImpl( "/USERS/USER/STUDENTID",        new ProcessStudentId() ),
    
    // Filter out unwanted personal information at this early stage
    // Note institution email is left in and only personal email removed.
    new FilterMatcherImpl( "/USERS/USER/DATES/BIRTH",      new ProcessOmit() ),
    new FilterMatcherImpl( "/USERS/USER/ADDRESS",          new ProcessOmit() ),
    new FilterMatcherImpl( "/USERS/USER/PHONES",           new ProcessOmit() ),
    new FilterMatcherImpl( "/USERS/USER/EMAILADDRESS",     new ProcessOmit() ),
    new FilterMatcherImpl( "/USERS/USER/WEBPAGE",          new ProcessOmit() ),
    new FilterMatcherImpl( "/USERS/USER/REGISTRY",         new ProcessOmit() ),
    
    // Copy out any other node but filter children
    new FilterMatcherImpl(                                 new ProcessOther() )          
  };

  public UsersFilter(
          XMLEventReader reader, 
          XMLStreamWriter writer, 
          FullFilterContext<BubbleCombinerContext, ReaderNodeContext, WriterNodeContext> context, 
          StaxFilterConfiguration config )
  {
    super( reader, writer, context, config );
    setMatchers( matchers );
  }

  class ProcessStudentId implements StartElementHandler
  {
    @Override
    public void handleStartElement() throws XMLStreamException
    {
      ReaderNodeContext node = getContext().getReaderNodeContext();
      ReaderNodeContext parentnode = getContext().getReaderNodeContext( 1 );
      String studentid = node.getAttributeValue( Names.VALUEATTRIBUTE );
      addStudentIfInteresting( studentid );
      String userid = parentnode.getAttributeValue( Names.IDATTRIBUTE );
      
      // Record the one to one relationship both ways
      getGeneralMap().put( "sid->user", studentid, userid  );
      getGeneralMap().put( "user->sid", userid,    studentid  );

      node.setWritePlan( new ElementWritePlan( node.getStartElement() ) );
    }
  }

  class ProcessOmit implements StartElementHandler
  {
    @Override
    public void handleStartElement() throws XMLStreamException
    {
      getContext().getReaderNodeContext().setMode( Mode.OMIT );
      getContext().getReaderNodeContext().setWritePlan( null );
    }
  }

  class ProcessOmitted implements StartElementHandler
  {
    @Override
    public void handleStartElement() throws XMLStreamException
    {
      getContext().getReaderNodeContext().setWritePlan( null );
    }
  }

  class ProcessOther implements StartElementHandler
  {
    @Override
    public void handleStartElement() throws XMLStreamException
    {
      ReaderNodeContext node = getContext().getReaderNodeContext();
      node.setWritePlan( new ElementWritePlan( node.getStartElement() ) );
    }
  }

  public void addStudentIfInteresting( String sid )
  {
    if ( sid == null ) return;
    if ( sid.length() != 8 ) return;
    for ( char c : sid.toCharArray() )
      if ( c < '0' || c > '9' )
        return;
    
    if ( sid.charAt( 0 ) == '3' || sid.charAt( 0 ) == '7' )
      getContext().getFilterContext().getInterestingStudentIds().add( sid );
  }
}
