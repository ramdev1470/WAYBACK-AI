using System.IO;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.SceneManagement;

namespace Wayback.Proof.Editor
{
    /// <summary>
    /// Produces the disposable Phase 1A APK. It contains no user location,
    /// camera access, Google keys, or billing configuration.
    /// </summary>
    public static class AndroidProofBuild
    {
        private const string ScenePath = "Assets/Scenes/Proof.unity";
        private const string ApkPath = "Builds/WAYBACK-CesiumProof.apk";

        [MenuItem("WAYBACK/Build Phase 1A Android Proof")]
        public static void Build()
        {
            EnsureScene();
            EditorBuildSettings.scenes = new[] { new EditorBuildSettingsScene(ScenePath, true) };
            PlayerSettings.Android.targetArchitectures = AndroidArchitecture.ARM64;

            if (EditorUserBuildSettings.activeBuildTarget != BuildTarget.Android)
            {
                Debug.Log("Switch the active build target to Android, then run WAYBACK > Build Phase 1A Android Proof again.");
                EditorUserBuildSettings.SwitchActiveBuildTarget(BuildTargetGroup.Android, BuildTarget.Android);
                return;
            }

            var projectRoot = Directory.GetParent(Application.dataPath)?.FullName;
            var outputPath = Path.Combine(projectRoot ?? ".", ApkPath);
            var outputDirectory = Path.GetDirectoryName(outputPath);
            if (string.IsNullOrEmpty(outputDirectory))
            {
                throw new BuildFailedException("Could not determine the APK output directory.");
            }
            Directory.CreateDirectory(outputDirectory);

            var report = BuildPipeline.BuildPlayer(new BuildPlayerOptions
            {
                scenes = new[] { ScenePath },
                locationPathName = outputPath,
                target = BuildTarget.Android,
                options = BuildOptions.Development | BuildOptions.AllowDebugging
            });

            if (report.summary.result != UnityEditor.Build.Reporting.BuildResult.Succeeded)
            {
                throw new BuildFailedException($"Android proof build failed: {report.summary.result}");
            }

            Debug.Log($"WAYBACK Phase 1A APK created: {outputPath} ({report.summary.totalSize} bytes)");
        }

        private static void EnsureScene()
        {
            if (File.Exists(ScenePath))
            {
                return;
            }

            var scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
            EditorSceneManager.SaveScene(scene, ScenePath);
        }
    }
}
