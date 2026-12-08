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
package uk.ac.leedsbeckett.bubblecarver.util;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.EnumSet;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.file.SimplePathVisitor;

/**
 *
 * @author maber01
 */
public class FileUtilities
{
  static void overwriteIfDifferent( 
          Path source, 
          BasicFileAttributes sourceattrs, 
          Path destination, 
          BasicFileAttributes destattrs
        ) throws IOException
  {
    if ( destattrs != null && 
         destattrs.size() == sourceattrs.size() &&
         FileUtils.contentEquals( source.toFile(), destination.toFile() )   )
    {
      // Destination already identical so just delete source
      Files.deleteIfExists( source );
      return;
    }
    // Destination absent or different
    Files.deleteIfExists( destination );
    Files.move( source, destination, ATOMIC_MOVE );
  }

  // One file...
  public static void overwriteFileIfDifferent( Path source, Path destination ) throws IOException
  {
    if ( !Files.exists( source ) )
      throw new IOException( "Cannot overwrite destination because source doesn't exist." );
    
    BasicFileAttributes sourceattrs = Files.readAttributes( source, BasicFileAttributes.class );
    BasicFileAttributes destattrs = 
            Files.exists( destination ) 
            ? Files.readAttributes( destination, BasicFileAttributes.class )
            : null;
    overwriteIfDifferent( source, sourceattrs, destination, destattrs );    
  }
  
  // Shallow processing of source directory ignoring subdirectories
  public static void overwriteFilesIfDifferent(Path sourceDir, Path destinationDir) throws IOException
  {
    Files.walkFileTree( sourceDir, EnumSet.noneOf( FileVisitOption.class ), 1, 
      new SimplePathVisitor()
      {
        @Override
        public FileVisitResult visitFile( Path source, BasicFileAttributes sourceattrs ) throws IOException
        {
          Path destination = destinationDir.resolve( source.getFileName() );
          BasicFileAttributes destattrs = 
                  Files.exists( destination ) 
                  ? Files.readAttributes( destination, BasicFileAttributes.class )
                  : null;
          overwriteIfDifferent( source, sourceattrs, destination, destattrs );
          return FileVisitResult.CONTINUE;
        }              
      }
    );
  }       

  // Shallow processing of source directory ignoring subdirectories
  public static void deleteAllFiles( Path sourceDir ) throws IOException
  {
    Files.walkFileTree( sourceDir, EnumSet.noneOf( FileVisitOption.class ), 1, 
      new SimplePathVisitor()
      {
        @Override
        public FileVisitResult visitFile( Path source, BasicFileAttributes sourceattrs ) throws IOException
        {
          Files.deleteIfExists( source );
          return FileVisitResult.CONTINUE;
        }              
      }
    );
  }       

}
