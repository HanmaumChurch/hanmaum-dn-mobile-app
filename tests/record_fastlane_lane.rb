# Evaluates the real Fastfile with recorded actions: no signing, no build, no upload.
# Usage: ruby record_fastlane_lane.rb <Fastfile> <lane> [failing action]
require "json"
require "tmpdir"

fastfile, lane_name, failing_action = ARGV
LANES = {}
CALLS = []
FAILING = failing_action

def default_platform(_name); end

def platform(_name)
  yield
end

def desc(_text); end

def lane(name, &block)
  LANES[name] = block
end

def private_lane(name, &block)
  LANES[name] = block
  define_method(name) { |options = {}| block.call(options) }
end

RESULTS = { build_app: "/recorded/HanmaumDnApp.ipa", app_store_connect_api_key: "recorded-key" }.freeze
%i[app_store_connect_api_key setup_ci match update_code_signing_settings build_app sh
   upload_to_testflight upload_to_app_store].each do |action|
  define_method(action) do |*arguments|
    CALLS << [action, arguments]
    raise "#{action} failed" if action.to_s == FAILING
    RESULTS[action]
  end
end

ENV["APP_STORE_CONNECT_API_KEY_ID"] = "recorded"
ENV["APP_STORE_CONNECT_API_ISSUER_ID"] = "recorded"
ENV["APP_STORE_CONNECT_API_KEY_BASE64"] = ""
ENV["sigh_com.hanmaum.dn.mobile.HanmaumDnApp_appstore_profile-name"] = "recorded-prod"
ENV["sigh_com.hanmaum.dn.mobile.ios.st_appstore_profile-name"] = "recorded-st"

source = File.read(fastfile)
status = 0
Dir.mktmpdir do |directory|
  Dir.chdir(directory) do
    begin
      eval(source, binding, fastfile)
      LANES.fetch(lane_name.to_sym).call({})
    rescue RuntimeError => e
      warn e.message
      status = 1
    end
  end
end
puts JSON.generate(CALLS)
exit status
