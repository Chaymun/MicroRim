using System;
using System.Diagnostics;
using System.IO;
using System.IO.Compression;
using System.Reflection;

// Самораспаковывающийся лаунчер MicroRim: встроенный zip распаковывается
// в %TEMP%\MicroRim при первом запуске, затем стартует игра со встроенной JRE.
static class Sfx
{
    static void Main()
    {
        string dir = Path.Combine(Path.GetTempPath(), "MicroRim");
        string jar = Path.Combine(dir, "microrim.jar");

        if (!File.Exists(jar))
        {
            if (Directory.Exists(dir))
            {
                Directory.Delete(dir, true);
            }

            Directory.CreateDirectory(dir);

            using (Stream stream = Assembly.GetExecutingAssembly().GetManifestResourceStream("microrim.zip"))
            using (ZipArchive archive = new ZipArchive(stream, ZipArchiveMode.Read))
            {
                archive.ExtractToDirectory(dir);
            }
        }

        Process.Start(new ProcessStartInfo
        {
            FileName = Path.Combine(dir, "runtime", "bin", "javaw.exe"),
            Arguments = "-jar \"" + jar + "\"",
            WorkingDirectory = dir,
            UseShellExecute = false
        });
    }
}
